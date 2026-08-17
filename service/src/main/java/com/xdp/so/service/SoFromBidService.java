package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.request.SoRequest;
import com.xdp.so.dto.response.SoResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * #7 — Tạo SO (scm-so) từ BID (Quote sale-service). Fetch Quote + items cross-service → build SoRequest →
 * createV2 → nếu {@code syncToSap}: {@link SoHeaderService#approveAndSyncToSap} (APPROVED + đẩy SAP ngay #7.3),
 * ngược lại giữ NEW = nháp (#7.2).
 *
 * <p>⚠ MAPPING BEST-EFFORT (first-cut, fix trên dev với master UAT — xem TODO(dev) trong {@link #buildSoRequest}).
 * Các field tổ chức là ID md_service của CRM, KHÁC ID scm của SO → cần dịch qua CODE. First-cut chỉ map field
 * trực tiếp + seed extData (#4 điều kiện/thành phần giá + bidId/bidCode) + snapshot BID item cho dev.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SoFromBidService {

    private final SaleQuoteClient saleQuoteClient;
    private final BusinessPlanClient businessPlanClient;
    private final SoHeaderService soHeaderService;
    private final ItemClient itemClient; // productId (CRM = scm_inv item id) -> itemCode/itemName cho SO transaction

    // SO TỪ PAKD (mới, song song với SO-from-BID): dòng hàng lấy từ business_plan_revenue (nguồn tin cậy),
    // header thương mại vẫn lấy từ Quote gắn PAKD (giữ quote làm SoT commercial như hiện tại).
    @Transactional
    public SoResponse createFromPakd(RequestContext context, Long businessPlanId, boolean syncToSap, Set<Long> selectedProductIds) {
        Map<String, Object> bp = businessPlanClient.getBusinessPlan(context.getCompanyId(), context.getRequester(), businessPlanId);
        if (bp == null) {
            throw new IllegalArgumentException("PAKD (business_plan) không tồn tại hoặc không đọc được: " + businessPlanId);
        }
        Long quoteId = num(bp.get("quoteId"));
        Map<String, Object> quote = quoteId != null
                ? saleQuoteClient.getQuote(context.getCompanyId(), context.getRequester(), quoteId)
                : null;
        Map<String, Object> headerSrc = quote != null ? quote : bp; // fallback nếu PAKD chưa gắn quote

        // TASK-007361 — trường SO tạo OPTIONAL trên PAKD; kiểm tra bắt buộc ở BƯỚC TẠO SO này, báo lỗi RÕ RÀNG
        // (liệt kê đúng field còn thiếu) để user biết cần bổ sung gì trên PAKD. TODO(TASK-006869): thay bằng
        // require-config theo SO type. Tạm thời: Loại đơn hàng (SO type) là tối thiểu bắt buộc.
        List<String> missing = new ArrayList<>();
        if (str(headerSrc, "soTypeCode") == null || str(headerSrc, "soTypeCode").isBlank())
            missing.add("Loại đơn hàng (SO type)");
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                "Không tạo được SO — thiếu thông tin bắt buộc: " + String.join(", ", missing)
                + ". Vui lòng bổ sung trên PAKD rồi tạo lại SO.");
        }

        List<Map<String, Object>> revenues = asList(bp.get("revenues"));

        // #14: chỉ tạo SO với hàng hóa người dùng chọn (checkbox theo productId). null/rỗng = lấy tất cả.
        if (selectedProductIds != null && !selectedProductIds.isEmpty()) {
            List<Map<String, Object>> picked = new ArrayList<>();
            for (Map<String, Object> r : revenues) {
                if (selectedProductIds.contains(num(r.get("productId")))) picked.add(r);
            }
            revenues = picked;
        }

        // Thành phần giá KHÔNG có trên business_plan_revenue — lấy từ báo giá (quote item.priceSnapshot)
        // theo productId để kế thừa (read-only) xuống dòng SO. Chỉ luồng PAKD làm việc này.
        Map<Long, Map<String, Object>> priceSnapshotByProduct = new HashMap<>();
        if (quoteId != null) {
            for (Map<String, Object> qi : saleQuoteClient.getQuoteItems(context.getCompanyId(), context.getRequester(), quoteId)) {
                Long pid = num(qi.get("productId"));
                Object ps = qi.get("priceSnapshot");
                if (pid != null && ps instanceof Map) {
                    //noinspection unchecked
                    priceSnapshotByProduct.put(pid, (Map<String, Object>) ps);
                }
            }
        }

        SoRequest request = buildSoRequest(context, headerSrc, revenues, quoteId, priceSnapshotByProduct);
        if (request.getHeader() != null && request.getHeader().getExtData() != null) {
            request.getHeader().getExtData().put("businessPlanId", businessPlanId);
            request.getHeader().getExtData().put("businessPlanCode", str(bp, "code"));
        }
        SoResponse response = soHeaderService.createV2(context, request);

        Long soId = response != null && response.getHeader() != null ? response.getHeader().getId() : null;
        if (syncToSap && soId != null) {
            soHeaderService.approveAndSyncToSap(context, soId);
            log.info("SO tạo từ PAKD {} (quote {}) -> soId {} + đẩy SAP ngay", businessPlanId, quoteId, soId);
        } else {
            log.info("SO tạo từ PAKD {} (quote {}) -> soId {} (nháp, chưa đồng bộ SAP)", businessPlanId, quoteId, soId);
        }
        return response;
    }

    @Transactional
    public SoResponse createFromBid(RequestContext context, Long bidId, boolean syncToSap) {
        Map<String, Object> quote = saleQuoteClient.getQuote(context.getCompanyId(), context.getRequester(), bidId);
        if (quote == null) {
            throw new IllegalArgumentException("BID (Quote) không tồn tại hoặc không đọc được: " + bidId);
        }
        List<Map<String, Object>> quoteItems = saleQuoteClient.getQuoteItems(context.getCompanyId(), context.getRequester(), bidId);

        SoRequest request = buildSoRequest(context, quote, quoteItems, bidId, null); // BID không kế thừa thành phần giá (chỉ PAKD)
        SoResponse response = soHeaderService.createV2(context, request);

        Long soId = response != null && response.getHeader() != null ? response.getHeader().getId() : null;
        if (syncToSap && soId != null) {
            soHeaderService.approveAndSyncToSap(context, soId);
            log.info("SO tạo từ BID {} -> soId {} + đẩy SAP ngay", bidId, soId);
        } else {
            log.info("SO tạo từ BID {} -> soId {} (nháp, chưa đồng bộ SAP)", bidId, soId);
        }
        return response;
    }

    private SoRequest buildSoRequest(RequestContext context, Map<String, Object> quote, List<Map<String, Object>> quoteItems, Long bidId,
                                     Map<Long, Map<String, Object>> priceSnapshotByProduct) {
        SoHeaderDTO header = new SoHeaderDTO();
        header.setName(str(quote, "quoteName"));
        header.setContractNo(str(quote, "quoteNumber")); // tham chiếu BID
        // Currency: đọc quote.currencyCode (sale-service đã resolve từ currencyExchangeRateId, default VND).
        // exchangeRate: quote.exchangeRate (snapshot BID), fallback 1.0.
        String currency = str(quote, "currencyCode");
        if (currency == null || currency.isBlank()) currency = "VND";
        header.setCurrency(currency);
        BigDecimal exchangeRate = dec(quote, "exchangeRate");
        if (exchangeRate == null) exchangeRate = BigDecimal.ONE;
        header.setExchangeRate(exchangeRate);
        // #15: Đối tác bảo hiểm tự động flow từ báo giá/PAKD (quote.insuranceVendorId) xuống SO.
        header.setInsuranceVendorId(num(quote.get("insuranceVendorId")));
        // TASK-007361 — trường SO bổ sung từ BID (header) → SO header.
        header.setType(str(quote, "soTypeCode"));                 // Loại đơn hàng
        header.setShipToId(num(quote.get("shipToAccountId")));    // Khách hàng nhận (FK CRM account)
        // TODO(dev): setCustomerCode/setCustomerId (accountId -> code md_service);
        // TODO(dev): dịch org ids md_service -> scm qua CODE: saleOrg/saleGroup/saleOffice/channel/division/paymentTerm/incoterm/pol/pod

        Map<String, Object> extData = new HashMap<>();
        extData.put("bidId", bidId);
        extData.put("bidCode", str(quote, "quoteNumber"));
        // TASK-007361 — ngày giao + địa chỉ giao (header) → extData (Stavian SO ext đọc: first/last delivery, latest shipping, delivery address).
        extData.put("firstDeliveryDate", quote.get("firstDeliveryDate"));
        extData.put("lastDeliveryDate", quote.get("lastDeliveryDate"));
        extData.put("latestShippingDate", quote.get("latestShippingDate"));
        extData.put("deliveryAddressId", quote.get("accountShippingAddressId"));
        // TODO(dev): seed #4 — fetch PriceStrategy theo quote.strategyId -> extData.conditionGroups + componentStructure + sellPriceFormula
        header.setExtData(extData);

        // productId (CRM product = scm_inv item id, dùng chung id trên dev) -> itemCode/itemName.
        // SO processor phân giải dòng hàng theo itemCode (BaseTransactionHandler.getMapByCodes ->
        // SoTransactionBusiness getItemDTOMap().getOrDefault(itemCode,...)); thiếu itemCode => 0 dòng hợp lệ
        // => "Hàng hóa không được để trống". Batch-resolve id->ItemDTO trước để lấy code.
        Set<Long> productIds = new HashSet<>();
        for (Map<String, Object> qi : quoteItems) {
            Long pid = num(qi.get("productId"));
            if (pid != null) productIds.add(pid);
        }
        Map<Long, ItemDTO> itemById = productIds.isEmpty()
                ? Map.of()
                : itemClient.getMapByIds(context, productIds);

        List<SoTransactionDTO> items = new ArrayList<>();
        for (Map<String, Object> qi : quoteItems) {
            SoTransactionDTO it = new SoTransactionDTO();
            it.setQuantity(dec(qi, "quantity"));
            it.setSellingPrice(dec(qi, "salePrice"));
            Long pid = num(qi.get("productId"));
            ItemDTO item = pid == null ? null : itemById.get(pid);
            if (item != null) {
                it.setItemId(item.getId());
                it.setItemCode(item.getCode());
                it.setItemName(item.getName());
                it.setUnit(item.getUnit()); // ĐVT gốc của item (vd "CHAI") — validateBase bắt buộc unit
            } else if (pid != null) {
                it.setItemId(pid); // fallback: giữ id để resolver id->code (nếu có) vẫn xử lý được
                log.warn("SO-from-BID/PAKD: productId {} không tìm thấy trong scm_inv item — dòng có thể bị bỏ", pid);
            }
            // Kích thước tồn kho từ PAKD (plant/sloc/lot = mã, seed từ màn Stock) → mã site/warehouse/lot trên SO.
            // Resolver id-từ-code là việc downstream (SO processor / SAP push) — ở đây mang CODE.
            it.setSiteCode(str(qi, "plant"));
            it.setWarehouseCode(str(qi, "sloc"));
            it.setLotCode(str(qi, "lot"));
            // TASK-007361 — trường SO per-dòng từ BID. taxCode là mã (core); còn lại là id → extData
            // (id-space MDM; resolver id→code là downstream/ext + SAP push).
            it.setTaxCode(str(qi, "taxCode"));
            // TODO(dev): per-item ZPRxx conditions cho SAP push (#4)
            Map<String, Object> itExt = new HashMap<>();
            itExt.put("taxClassificationId", qi.get("taxClassificationId"));
            itExt.put("taxId", qi.get("taxId"));
            itExt.put("itemCategoryId", qi.get("itemCategoryId"));
            itExt.put("polId", qi.get("pol"));
            itExt.put("podId", qi.get("pod"));
            itExt.put("firstDeliveryDate", qi.get("firstDeliveryDate"));
            itExt.put("lastDeliveryDate", qi.get("lastDeliveryDate"));
            itExt.put("latestShippingDate", qi.get("latestShippingDate"));
            itExt.put("_bidQuoteItem", qi); // snapshot BID item để dev map field
            it.setExtData(itExt);
            // Thành phần giá kế thừa từ báo giá (theo productId) -> data.priceSnapshot; hiển thị read-only trên SO.
            if (priceSnapshotByProduct != null && pid != null) {
                Map<String, Object> ps = priceSnapshotByProduct.get(pid);
                if (ps != null && !ps.isEmpty()) {
                    Map<String, Object> data = it.getData() != null ? it.getData() : new HashMap<>();
                    data.put("priceSnapshot", ps);
                    it.setData(data);
                }
            }
            items.add(it);
        }
        TransactionRequest<SoTransactionDTO> item = new TransactionRequest<>();
        item.setTransactions(items);

        SoRequest request = new SoRequest();
        request.setHeader(header);
        request.setItem(item);
        return request;
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    private static BigDecimal dec(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        if (v == null) return null;
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long num(Object v) {
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).longValue();
        try {
            return Long.valueOf(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asList(Object v) {
        return v instanceof List ? (List<Map<String, Object>>) v : List.of();
    }
}
