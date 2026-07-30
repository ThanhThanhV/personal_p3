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
        if (saleUrl == null || saleUrl.isBlank()) {
            throw new IllegalStateException("nspace.service.crm-sale.URL chưa cấu hình trên scm-so — không gọi được sale-service");
        }
        String target = saleUrl + "/quote/" + quoteId + "/raw";
        try {
            Map<String, Object> body = restClient.get()
                    .uri(target)
                    .header("cid", String.valueOf(cid))
                    .header("uid", uid == null ? "system" : uid)
                    .header("key", saleKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object data = body == null ? null : body.get("data");
            return data instanceof Map ? (Map<String, Object>) data : null;
        } catch (Exception ex) {
            // Bề mặt hoá lý do thật (HTTP status / kết nối) để chẩn đoán không cần đào log pod.
            log.warn("SaleQuoteClient getQuote {} failed [{}]: {} — URL {}",
                    quoteId, ex.getClass().getSimpleName(), ex.getMessage(), target);
            throw new IllegalStateException("Đọc Quote " + quoteId + " từ sale-service lỗi ["
                    + ex.getClass().getSimpleName() + "]: " + ex.getMessage() + " — URL: " + target, ex);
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
