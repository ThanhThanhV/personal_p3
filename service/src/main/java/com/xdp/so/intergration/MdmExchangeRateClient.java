package com.xdp.so.intergration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.HttpUtils;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client lấy tỷ giá từ MDM.
 * Cập nhật tích hợp API thực tế: /md/exchange/search
 */
@Service
@Slf4j
public class MdmExchangeRateClient {

    @Value("${nspace.service.md.url}")
    private String mdService;

    @Value("${nspace.service.md.headers:{}}")
    private String mdHeaders;

    @Autowired
    private ObjectMapper objectMapper;

    public Optional<BigDecimal> getExchangeRate(RequestContext ctx, String fromCurrency, String toCurrency) {
        if (fromCurrency == null || toCurrency == null) {
            log.warn("[FR-013] MDM: fromCurrency hoặc toCurrency bị null");
            return Optional.empty();
        }

        // Case 1: Cùng loại tiền tệ -> rate = 1
        if (fromCurrency.equalsIgnoreCase(toCurrency)) {
            return Optional.of(BigDecimal.ONE);
        }

        String from = fromCurrency.trim().toUpperCase();
        String to = toCurrency.trim().toUpperCase();

        try {
            // Lấy danh sách tỷ giá theo fromUnit
            List<Map<String, Object>> exchangeList = fetchExchangeRates(ctx, from);
            if (exchangeList.isEmpty()) {
                // Fallback thử tìm ngược lại từ toUnit xem có cặp allowReverse không
                exchangeList = fetchExchangeRates(ctx, to);
            }

            if (exchangeList.isEmpty()) {
                log.warn("[FR-013] MDM: không lấy được danh sách tỷ giá, cid={}", ctx.getCompanyId());
                return Optional.empty();
            }

            // 1. Tìm cặp trực tiếp: fromUnit -> toUnit
            for (Map<String, Object> item : exchangeList) {
                if (!isActive(item)) {
                    continue;
                }

                String itemFrom = String.valueOf(item.get("fromUnit")).toUpperCase();
                String itemTo = String.valueOf(item.get("toUnit")).toUpperCase();

                if (from.equals(itemFrom) && to.equals(itemTo)) {
                    BigDecimal rate = extractBigDecimal(item.get("rate"));
                    if (rate != null && rate.signum() > 0) {
                        log.info("[FR-013] MDM Exchange Rate (Direct): {}→{} = {}", from, to, rate);
                        return Optional.of(rate);
                    }
                }
            }

            // 2. Tìm cặp nghịch đảo: toUnit -> fromUnit với allowReverse = 1
            for (Map<String, Object> item : exchangeList) {
                if (!isActive(item)) {
                    continue;
                }

                String itemFrom = String.valueOf(item.get("fromUnit")).toUpperCase();
                String itemTo = String.valueOf(item.get("toUnit")).toUpperCase();

                if (to.equals(itemFrom) && from.equals(itemTo)) {
                    Object allowReverse = item.get("allowReverse");
                    boolean canReverse = allowReverse != null && ("1".equals(allowReverse.toString()) || Boolean.parseBoolean(allowReverse.toString()));
                    if (canReverse) {
                        BigDecimal reverseRate = extractBigDecimal(item.get("rate"));
                        if (reverseRate != null && reverseRate.signum() > 0) {
                            BigDecimal calculatedRate = BigDecimal.ONE.divide(reverseRate, 10, RoundingMode.HALF_UP);
                            log.info("[FR-013] MDM Exchange Rate (Reverse): {}→{} = {}", from, to, calculatedRate);
                            return Optional.of(calculatedRate);
                        }
                    }
                }
            }

            log.warn("[FR-013] MDM: Không tìm thấy tỷ giá phù hợp cho {}→{}, cid={}", from, to, ctx.getCompanyId());
            return Optional.empty();

        } catch (Exception e) {
            log.error("[FR-013] MDM Exchange Rate error: {}→{}: {}", from, to, e.getMessage(), e);
            return Optional.empty();
        }
    }

    private List<Map<String, Object>> fetchExchangeRates(RequestContext ctx, String fromUnit) throws Exception {
        String encodedFromUnit = URLEncoder.encode(fromUnit, StandardCharsets.UTF_8);
        String url = mdService + "/exchange/search?page=0&size=999&fromUnit=" + encodedFromUnit;

        JsonObject headers = new JsonObject(mdHeaders != null && !mdHeaders.isBlank() ? mdHeaders : "{}")
                .put("cid", String.valueOf(ctx.getCompanyId()))
                .put("x-module-id", "md.dictionary-unit");

        if (ctx.getRequester() != null) {
            headers.put("uid", ctx.getRequester());
        }
        BaseResponse<?> response = HttpUtils.internalGetRequest(url, headers, Object.class);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return Collections.emptyList();
        }

        JsonNode rootNode = objectMapper.valueToTree(response.getData());
        JsonNode contentNode = rootNode.has("content") ? rootNode.get("content") : rootNode;

        if (contentNode != null && contentNode.isArray()) {
            return objectMapper.convertValue(contentNode, new TypeReference<List<Map<String, Object>>>() {});
        }

        return Collections.emptyList();
    }

    private boolean isActive(Map<String, Object> item) {
        Object status = item.get("status");
        return status != null && ("1".equals(status.toString()) || "true".equalsIgnoreCase(status.toString()));
    }

    private BigDecimal extractBigDecimal(Object val) {
        if (val == null) {
            return null;
        }
        try {
            return new BigDecimal(val.toString());
        } catch (Exception e) {
            return null;
        }
    }
}