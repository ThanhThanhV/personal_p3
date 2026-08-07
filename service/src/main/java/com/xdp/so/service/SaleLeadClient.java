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
 * Đọc Lead từ sale-service-v3 để tạo SO thẳng từ Lead (quy trình BID root=Lead, không qua Báo giá).
 * GET /lead/{id}/raw (header) + /lead/{id}/items (dòng hàng lead_item). Cùng contract với
 * {@link SaleQuoteClient}: header cid/uid/key, bao envelope {data}, lỗi đọc dòng hàng → list rỗng.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SaleLeadClient {

    private final RestClient restClient;

    @Value("${nspace.service.crm-sale.URL:}")
    private String saleUrl;
    @Value("${nspace.service.crm-sale.key:}")
    private String saleKey;

    @SuppressWarnings("unchecked")
    public Map<String, Object> getLead(Long cid, String uid, Long leadId) {
        if (saleUrl == null || saleUrl.isBlank()) {
            throw new IllegalStateException("nspace.service.crm-sale.URL chưa cấu hình trên scm-so — không gọi được sale-service");
        }
        String target = saleUrl + "/lead/" + leadId + "/raw";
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
            log.warn("SaleLeadClient getLead {} failed [{}]: {} — URL {}",
                    leadId, ex.getClass().getSimpleName(), ex.getMessage(), target);
            throw new IllegalStateException("Đọc Lead " + leadId + " từ sale-service lỗi ["
                    + ex.getClass().getSimpleName() + "]: " + ex.getMessage() + " — URL: " + target, ex);
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getLeadItems(Long cid, String uid, Long leadId) {
        if (saleUrl == null || saleUrl.isBlank()) return List.of();
        try {
            Map<String, Object> body = restClient.get()
                    .uri(saleUrl + "/lead/" + leadId + "/items")
                    .header("cid", String.valueOf(cid))
                    .header("uid", uid == null ? "system" : uid)
                    .header("key", saleKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object data = body == null ? null : body.get("data");
            return data instanceof List ? (List<Map<String, Object>>) data : List.of();
        } catch (Exception ex) {
            log.warn("SaleLeadClient getLeadItems {} failed: {}", leadId, ex.getMessage());
            return List.of();
        }
    }
}
