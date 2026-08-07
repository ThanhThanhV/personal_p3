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
    private final SaleLeadClient saleLeadClient;
    private final BusinessPlanClient businessPlanClient;
    private final SoHeaderService soHeaderService;
    private final ItemClient itemClient; // productId (CRM = scm_inv item id) -> itemCode/itemName cho SO transaction

    /**
     * Nguồn dựng header SO. Cùng endpoint /create-from-bid phục vụ 2 quy trình: root=Quote (báo giá)
     * và root=Lead (tạo SO thẳng từ Lead). Khác nhau ở tên field header + khoá extData tham chiếu.
     */
    private enum Source {
        BID("quoteName", "quoteNumber", "bidId", "bidCode"),
        LEAD("leadName", "leadCode", "leadId", "leadCode");

        final String nameKey;
        final String codeKey;
        final String extIdKey;
        final String extCodeKey;

        Source(String nameKey, String codeKey, String extIdKey, String extCodeKey) {
            this.nameKey = nameKey;
            this.codeKey = codeKey;
            this.extIdKey = extIdKey;
            this.extCodeKey = extCodeKey;
        }
    }

    // SO TỪ PAKD (mới, song song với SO-from-BID): dòng hàng lấy từ business_plan_revenue (nguồn tin cậy),
    // header thương mại vẫn lấy từ Quote gắn PAKD (giữ quote làm SoT commercial như hiện tại).
    @Transactional
    public SoResponse createFromPakd(RequestContext context, Long businessPlanId, boolean syncToSap) {
        Map<String, Object> bp = businessPlanClient.getBusinessPlan(context.getCompanyId(), context.getRequester(), businessPlanId);
        if (bp == null) {
            throw new IllegalArgumentException("PAKD (business_plan) không tồn tại hoặc không đọc được: " + businessPlanId);
        }
        Long quoteId = num(bp.get("quoteId"));
        Map<String, Object> quote = quoteId != null
                ? saleQuoteClient.getQuote(context.getCompanyId(), context.getRequester(), quoteId)
                : null;
        Map<String, Object> headerSrc = quote != null ? quote : bp; // fallback nếu PAKD chưa gắn quote
        List<Map<String, Object>> revenues = asList(bp.get("revenues"));

        SoRequest request = buildSoRequest(context, headerSrc, revenues, quoteId, Source.BID);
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

    /**
     * Endpoint dùng chung cho 2 quy trình. {@code bidId} thử đọc Quote trước; không có Quote nào mang id đó
     * thì coi là Lead (quy trình BID root=Lead, dòng hàng từ lead_item) — sale-service trả data=null cho
     * id không tồn tại nên phân biệt được mà không cần thêm param nguồn.
     */
    @Transactional
    public SoResponse createFromBid(RequestContext context, Long bidId, boolean syncToSap) {
        Map<String, Object> quote = saleQuoteClient.getQuote(context.getCompanyId(), context.getRequester(), bidId);

        Source source;
        Map<String, Object> headerSrc;
        List<Map<String, Object>> items;
        if (quote != null) {
            source = Source.BID;
            headerSrc = quote;
            items = saleQuoteClient.getQuoteItems(context.getCompanyId(), context.getRequester(), bidId);
        } else {
            Map<String, Object> lead = saleLeadClient.getLead(context.getCompanyId(), context.getRequester(), bidId);
            if (lead == null) {
                throw new IllegalArgumentException(
                        "Nguồn tạo SO không tồn tại hoặc không đọc được (không phải Quote/BID lẫn Lead): " + bidId);
            }
            source = Source.LEAD;
            headerSrc = lead;
            items = saleLeadClient.getLeadItems(context.getCompanyId(), context.getRequester(), bidId);
        }

        SoRequest request = buildSoRequest(context, headerSrc, items, bidId, source);
        SoResponse response = soHeaderService.createV2(context, request);

        Long soId = response != null && response.getHeader() != null ? response.getHeader().getId() : null;
        if (syncToSap && soId != null) {
            soHeaderService.approveAndSyncToSap(context, soId);
            log.info("SO tạo từ {} {} -> soId {} + đẩy SAP ngay", source, bidId, soId);
        } else {
            log.info("SO tạo từ {} {} -> soId {} (nháp, chưa đồng bộ SAP)", source, bidId, soId);
        }
        return response;
    }

    private SoRequest buildSoRequest(RequestContext context, Map<String, Object> quote, List<Map<String, Object>> quoteItems, Long bidId, Source source) {
        SoHeaderDTO header = new SoHeaderDTO();
        header.setName(str(quote, source.nameKey));
        header.setContractNo(str(quote, source.codeKey)); // tham chiếu nguồn
        // Currency: đọc quote.currencyCode (sale-service đã resolve từ currencyExchangeRateId, default VND).
        // Lead chưa có cột tiền tệ → rơi về VND / 1.0.
        String currency = str(quote, "currencyCode");
        if (currency == null || currency.isBlank()) currency = "VND";
        header.setCurrency(currency);
        BigDecimal exchangeRate = dec(quote, "exchangeRate");
        if (exchangeRate == null) exchangeRate = BigDecimal.ONE;
        header.setExchangeRate(exchangeRate);
        // TODO(dev): setType (SO type mặc định); setCustomerCode/setCustomerId (accountId -> code md_service);
        // TODO(dev): dịch org ids md_service -> scm qua CODE: saleOrg/saleGroup/saleOffice/channel/division/paymentTerm/incoterm/pol/pod

        Map<String, Object> extData = new HashMap<>();
        extData.put(source.extIdKey, bidId);
        extData.put(source.extCodeKey, str(quote, source.codeKey));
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
            // TODO(dev): site/warehouse/lot; per-item ZPRxx conditions cho SAP push (#4)
            Map<String, Object> itExt = new HashMap<>();
            itExt.put("_bidQuoteItem", qi); // snapshot BID item để dev map field
            it.setExtData(itExt);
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
