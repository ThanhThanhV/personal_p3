package com.xdp.so.service;

import com.xdp.lib.dto.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolve CORE MDM catalog id → code (sale_org, sale_office, sale_group, distribution_channel,
 * division, payment_term) cho SAP push enrichment. Pattern giống {@code SapPushLookupService}
 * bên md-service-v3 — Ticket #19 SAP CREATE_SALES_ORDER cần code SAP, KHÔNG ID CRM.
 *
 * <p>Cache in-memory per process — catalog id ổn định, refresh bằng restart pod.
 */
@Service
@Slf4j
public class SapPushLookupService {

    @Value("${nspace.service.md.URL}")
    private String coreMdmUrl;

    @Value("${nspace.service.md.key}")
    private String coreMdmKey;

    private final Map<String, Map<Long, String>> cache = new ConcurrentHashMap<>();

    public String lookupSaleOrgCode(Long cid, String uid, Long id)              { return lookup(cid, uid, "scm/org",                  id); }
    public String lookupSalesOfficeCode(Long cid, String uid, Long id)          { return lookup(cid, uid, "scm/sales-office",        id); }
    public String lookupSalesGroupCode(Long cid, String uid, Long id)           { return lookup(cid, uid, "scm/sales-group",         id); }
    public String lookupDistributionChannelCode(Long cid, String uid, Long id)  { return lookup(cid, uid, "scm/distribution-channel", id); }
    public String lookupDivisionCode(Long cid, String uid, Long id)             { return lookup(cid, uid, "scm/division-group",      id); }
    public String lookupTermCode(Long cid, String uid, Long id)                 { return lookup(cid, uid, "erp/term",                id); }

    private String lookup(Long cid, String uid, String pathSegment, Long id) {
        if (id == null) return null;
        String cacheKey = pathSegment + ":" + cid;
        Map<Long, String> tableCache = cache.computeIfAbsent(cacheKey, k -> new ConcurrentHashMap<>());
        String cached = tableCache.get(id);
        if (cached != null) return cached;
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("uid", uid != null ? uid : "sap-sync");
            headers.set("cid", String.valueOf(cid));
            headers.set("key", coreMdmKey);
            HttpEntity<Void> req = new HttpEntity<>(headers);
            URI url = new URI(coreMdmUrl + "/" + pathSegment + "/" + id);
            ParameterizedTypeReference<BaseResponse<Map<String, Object>>> rt = new ParameterizedTypeReference<>() { };
            var response = new RestTemplate().exchange(url, HttpMethod.GET, req, rt);
            Map<String, Object> body = response.getBody() == null ? null : response.getBody().getData();
            if (body == null) return null;
            Object code = body.getOrDefault("code", body.get("accountCode"));
            String codeStr = code == null ? null : String.valueOf(code);
            if (codeStr != null) tableCache.put(id, codeStr);
            return codeStr;
        } catch (Exception ex) {
            log.warn("SapPushLookup {}/{} failed: {}", pathSegment, id, ex.getMessage());
            return null;
        }
    }
}
