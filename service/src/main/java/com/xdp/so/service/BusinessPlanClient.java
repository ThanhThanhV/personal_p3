package com.xdp.so.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Đọc PAKD (business_plan) từ crm-md-service-v3 để tạo SO TỪ PAKD (mới, song song với SO-from-BID).
 * GET /business-plan/{id} → {data: {quoteId, revenues:[...], ...}}. Header cid/uid/key.
 * Dùng lại URL md-service (nspace.service.crm.url) + key S2S (nspace.service.crm-sale.key = API_KEY).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BusinessPlanClient {

    private final RestClient restClient;

    @Value("${nspace.service.crm.url:}")
    private String mdUrl;
    @Value("${nspace.service.crm-sale.key:}")
    private String mdKey;

    @SuppressWarnings("unchecked")
    public Map<String, Object> getBusinessPlan(Long cid, String uid, Long businessPlanId) {
        if (mdUrl == null || mdUrl.isBlank()) {
            throw new IllegalStateException("nspace.service.crm.url chưa cấu hình trên scm-so — không gọi được md-service");
        }
        String target = mdUrl + "/business-plan/" + businessPlanId + "/raw"; // /raw = S2S bỏ qua phân quyền record
        try {
            Map<String, Object> body = restClient.get()
                    .uri(target)
                    .header("cid", String.valueOf(cid))
                    .header("uid", uid == null ? "system" : uid)
                    .header("key", mdKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object data = body == null ? null : body.get("data");
            return data instanceof Map ? (Map<String, Object>) data : null;
        } catch (Exception ex) {
            log.warn("BusinessPlanClient getBusinessPlan {} failed [{}]: {} — URL {}",
                    businessPlanId, ex.getClass().getSimpleName(), ex.getMessage(), target);
            throw new IllegalStateException("Đọc PAKD " + businessPlanId + " từ md-service lỗi ["
                    + ex.getClass().getSimpleName() + "]: " + ex.getMessage() + " — URL: " + target, ex);
        }
    }
}
