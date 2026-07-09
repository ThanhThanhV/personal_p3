package com.xdp.so.intergration;

import com.fasterxml.jackson.core.type.TypeReference;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client lấy tỷ giá từ MDM.
 * FR-013 — OD-002: MDM Exchange Rate API chưa confirm.
 * Phase 1: stub — cùng tiền tệ trả 1, khác tiền tệ trả empty (block SO).
 * Phase 2: thay bằng real HTTP call khi OD-002 confirmed.
 */
@Service
@Slf4j
public class MdmExchangeRateClient {

    @Value("${nspace.service.crm.url}")
    private String crmUrl;

    @Value("${nspace.service.crm.headers}")
    private String crmHeaders;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Lấy tỷ giá từ fromCurrency sang toCurrency.
     * Trả Optional.empty() nếu không tìm thấy.
     */
    public Optional<BigDecimal> getExchangeRate(RequestContext ctx, String fromCurrency, String toCurrency) {
        // Case 1: cùng tiền tệ → rate = 1
        if (fromCurrency != null && fromCurrency.equalsIgnoreCase(toCurrency)) {
            return Optional.of(BigDecimal.ONE);
        }

        try {
            // Bước 1: Tìm ID của CurrencyExchangeRate record theo fromCurrency
            Optional<Long> rateId = findRateIdByCurrencyCode(ctx, fromCurrency);
            if (rateId.isEmpty()) {
                log.warn("[FR-013] MDM: Không tìm thấy exchange rate cho currency={}, cid={}", fromCurrency, ctx.getCompanyId());
                return Optional.empty();
            }

            // Bước 2: Lấy conversionRate theo ID
            String url = crmUrl + "/currency-exchange-rate/searchExchangeRateByIds?ids=" + rateId.get();
            JsonObject headers = new JsonObject(crmHeaders)
                    .put("cid", ctx.getCompanyId())
                    .put("uid", ctx.getRequester());

            BaseResponse<?> response = HttpUtils.internalGetRequest(url, headers, List.class);
            if (!response.isSuccess() || response.getData() == null) {
                return Optional.empty();
            }

            // Parse list và lấy conversionRate
            List<Map<String, Object>> list = objectMapper.convertValue(
                    response.getData(),
                    new TypeReference<List<Map<String, Object>>>() {});

            if (list == null || list.isEmpty()) {
                return Optional.empty();
            }

            Object rateObj = list.get(0).get("conversionRate");
            if (rateObj == null) {
                return Optional.empty();
            }

            BigDecimal rate = new BigDecimal(rateObj.toString());
            log.info("[FR-013] MDM Exchange Rate: {}→{} = {}", fromCurrency, toCurrency, rate);
            return Optional.of(rate);

        } catch (Exception e) {
            log.error("[FR-013] MDM Exchange Rate error: {}→{}: {}", fromCurrency, toCurrency, e.getMessage());
            return Optional.empty();   // fail-open cho exchange rate: không block SO vì lỗi tỷ giá MDM
        }
    }

    /**
     * Tìm ID của CurrencyExchangeRate record theo currency code.
     * Bắt buộc truyền cid đúng theo company đang gọi vì data scope theo company_id.
     */
    private Optional<Long> findRateIdByCurrencyCode(RequestContext ctx, String currencyCode) {
        try {
            String url = crmUrl + "/currency-exchange-rate/search?search=" + currencyCode;
            JsonObject headers = new JsonObject(crmHeaders)
                    .put("cid", ctx.getCompanyId())
                    .put("uid", ctx.getRequester());
            BaseResponse<?> response = HttpUtils.internalGetRequest(url, headers, Map.class);
            if (!response.isSuccess() || response.getData() == null) {
                return Optional.empty();
            }
            // Response là Page object: { pageSize, page, total, content: [ { id, currencyCode, ... } ] }
            Map<String, Object> data = objectMapper.convertValue(response.getData(), new TypeReference<>() {
            });

            Object contentObj = data.get("content");
            if (!(contentObj instanceof List<?> contentList) || contentList.isEmpty()) {
                return Optional.empty();
            }

            Object idObj = contentList.stream()
                    .filter(o -> o instanceof Map<?, ?>)
                    .map(o -> (Map<?, ?>) o)
                    .filter(m -> currencyCode.equalsIgnoreCase(String.valueOf(m.get("currencyCode"))))
                    .findFirst()
                    .map(m -> m.get("id"))
                    .orElse(null);

            if (idObj == null) {
                log.warn("[FR-013] MDM: search(\"{}\") trả về {} kết quả nhưng không có dòng nào khớp chính xác currencyCode",
                        currencyCode, contentList.size());
                return Optional.empty();
            }

            return Optional.of(Long.parseLong(idObj.toString()));
        } catch (Exception e) {
            log.warn("[FR-013] MDM: findRateIdByCurrencyCode({}) error: {}", currencyCode, e.getMessage());
            return Optional.empty();
        }
    }
}
