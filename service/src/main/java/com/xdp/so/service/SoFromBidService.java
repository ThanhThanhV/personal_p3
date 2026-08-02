package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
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
import java.util.List;
import java.util.Map;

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

        SoRequest request = buildSoRequest(headerSrc, revenues, quoteId);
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

        SoRequest request = buildSoRequest(quote, quoteItems, bidId);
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

    private SoRequest buildSoRequest(Map<String, Object> quote, List<Map<String, Object>> quoteItems, Long bidId) {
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
        // TODO(dev): setType (SO type mặc định); setCustomerCode/setCustomerId (accountId -> code md_service);
        // TODO(dev): dịch org ids md_service -> scm qua CODE: saleOrg/saleGroup/saleOffice/channel/division/paymentTerm/incoterm/pol/pod

        Map<String, Object> extData = new HashMap<>();
        extData.put("bidId", bidId);
        extData.put("bidCode", str(quote, "quoteNumber"));
        // TODO(dev): seed #4 — fetch PriceStrategy theo quote.strategyId -> extData.conditionGroups + componentStructure + sellPriceFormula
        header.setExtData(extData);

        List<SoTransactionDTO> items = new ArrayList<>();
        for (Map<String, Object> qi : quoteItems) {
            SoTransactionDTO it = new SoTransactionDTO();
            it.setQuantity(dec(qi, "quantity"));
            it.setSellingPrice(dec(qi, "salePrice"));
            // TODO(dev): productId -> itemCode/itemName; site/warehouse/lot; per-item ZPRxx conditions cho SAP push (#4)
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
