package com.xdp.so.stavian.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

/**
 * Proxy tồn kho LIVE cho lot editor màn SO (Stavian) — #5.3. Forward sang connector sap-integration-service
 * ({@code GET /integration/sap/stock/live-detail} = GET_STOCK_QUOTATION real-time), trả NGUYÊN shape
 * gom-theo-sloc + per-lot (mã lot SAP). FE match lot theo MÃ (option B, không cần map sang lot-id scm-inv).
 *
 * <p>{@code RestClient} là bean dùng chung (config module service); inject theo type nên stavian/ không
 * phụ thuộc service/. URL connector rỗng / lỗi mạng → trả list rỗng (không chặn tạo SO).
 */
@Slf4j
@Service
public class StavianSapStockService {

    private final RestClient restClient;

    @Value("${nspace.service.sap-integration.URL:}")
    private String connectorUrl;

    @Value("${nspace.service.sap-integration.key:}")
    private String connectorKey;

    public StavianSapStockService(RestClient restClient) {
        this.restClient = restClient;
    }

    /** Tồn khả dụng theo sloc + lot cho 1 material tại 1 plant. sloc/lot/po để trống = không lọc chiều đó. */
    public List<Map<String, Object>> liveDetail(String itemCode, String siteCode, String storageLocation,
                                                String lot, String poCode) {
        if (connectorUrl == null || connectorUrl.isBlank()) {
            return List.of();
        }
        try {
            String uri = UriComponentsBuilder.fromUriString(connectorUrl + "/integration/sap/stock/live-detail")
                    .queryParam("material", nz(itemCode))
                    .queryParam("plant", nz(siteCode))
                    .queryParam("storageLocation", nz(storageLocation))
                    .queryParam("lot", nz(lot))
                    .queryParam("poCode", nz(poCode))
                    .toUriString();
            List<Map<String, Object>> body = restClient.get()
                    .uri(uri)
                    .header("key", connectorKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Map<String, Object>>>() { });
            return body == null ? List.of() : body;
        } catch (Exception ex) {
            log.warn("StavianSapStock liveDetail failed item={} site={}: {}", itemCode, siteCode, ex.getMessage());
            return List.of();
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
