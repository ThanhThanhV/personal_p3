package com.xdp.so.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * #7 — Đọc BID (Quote) từ sale-service-v3 để tạo SO từ BID. GET /quote/{id} (header) + /quote/item/{id} (dòng).
 * Header cid/uid/key. Bao envelope {data}. URL rỗng / lỗi → null / list rỗng (không chặn).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SaleQuoteClient {

    private final RestClient restClient;

    @Value("${nspace.service.crm-sale.URL:}")
    private String saleUrl;
    @Value("${nspace.service.crm-sale.key:}")
    private String saleKey;

    @SuppressWarnings("unchecked")
    public Map<String, Object> getQuote(Long cid, String uid, Long quoteId) {
        if (saleUrl == null || saleUrl.isBlank()) return null;
        try {
            Map<String, Object> body = restClient.get()
                    .uri(saleUrl + "/quote/" + quoteId)
                    .header("cid", String.valueOf(cid))
                    .header("uid", uid == null ? "system" : uid)
                    .header("key", saleKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object data = body == null ? null : body.get("data");
            return data instanceof Map ? (Map<String, Object>) data : null;
        } catch (Exception ex) {
            log.warn("SaleQuoteClient getQuote {} failed: {}", quoteId, ex.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getQuoteItems(Long cid, String uid, Long quoteId) {
        if (saleUrl == null || saleUrl.isBlank()) return List.of();
        try {
            Map<String, Object> body = restClient.get()
                    .uri(saleUrl + "/quote/item/" + quoteId)
                    .header("cid", String.valueOf(cid))
                    .header("uid", uid == null ? "system" : uid)
                    .header("key", saleKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object data = body == null ? null : body.get("data");
            return data instanceof List ? (List<Map<String, Object>>) data : List.of();
        } catch (Exception ex) {
            log.warn("SaleQuoteClient getQuoteItems {} failed: {}", quoteId, ex.getMessage());
            return List.of();
        }
    }
}
