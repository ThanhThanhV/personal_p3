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
import java.math.RoundingMode;
import java.util.HashMap;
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
     *
     * Chỉ gọi CRM 1 lần duy nhất (/search/all) — endpoint này trả sẵn conversionRate
     * (raw, tính theo đồng mặc định company) cho TOÀN BỘ currency, nên không cần bước
     * 2 gọi searchExchangeRateByIds nữa. Tự tính cross-rate: rate(from→to) = raw(to)/raw(from).
     * Cách này đúng với MỌI cặp currency, không chỉ đúng khi toCurrency = đồng mặc định
     * (khác với công thức baseRate/item.conversionRate mà searchExchangeRateByIds dùng).
     */
    public Optional<BigDecimal> getExchangeRate(RequestContext ctx, String fromCurrency, String toCurrency) {
        // Case 1: cùng tiền tệ → rate = 1
        if (fromCurrency != null && fromCurrency.equalsIgnoreCase(toCurrency)) {
            return Optional.of(BigDecimal.ONE);
        }

        try {
            Map<String, BigDecimal> rawRates = fetchAllRawConversionRates(ctx);
            if (rawRates.isEmpty()) {
                log.warn("[FR-013] MDM: không lấy được danh sách tỷ giá, cid={}", ctx.getCompanyId());
                return Optional.empty();
            }

            BigDecimal rawFrom = rawRates.get(fromCurrency == null ? null : fromCurrency.toUpperCase());
            BigDecimal rawTo = rawRates.get(toCurrency == null ? null : toCurrency.toUpperCase());
            if (rawFrom == null || rawTo == null || rawFrom.signum() == 0) {
                log.warn("[FR-013] MDM: Không tìm thấy tỷ giá cho {}→{} (rawFrom={}, rawTo={}), cid={}",
                        fromCurrency, toCurrency, rawFrom, rawTo, ctx.getCompanyId());
                return Optional.empty();
            }

            BigDecimal rate = rawTo.divide(rawFrom, 10, RoundingMode.HALF_UP);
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
    private Map<String, BigDecimal> fetchAllRawConversionRates(RequestContext ctx) throws Exception {
        String url = crmUrl + "/currency-exchange-rate/search/all";
        JsonObject headers = new JsonObject(crmHeaders)
                .put("cid", ctx.getCompanyId())
                .put("uid", ctx.getRequester());
        BaseResponse<?> response = HttpUtils.internalGetRequest(url, headers, List.class);
        if (!response.isSuccess() || response.getData() == null) {
            return Map.of();
        }

        List<Map<String, Object>> list = objectMapper.convertValue(
                response.getData(), new TypeReference<List<Map<String, Object>>>() {});
        if (list == null || list.isEmpty()) {
            return Map.of();
        }

        Map<String, BigDecimal> result = new HashMap<>();
        for (Map<String, Object> item : list) {
            Object codeObj = item.get("currencyCode");
            Object rateObj = item.get("conversionRate");
            if (codeObj == null || rateObj == null) {
                continue;
            }
            result.put(String.valueOf(codeObj).toUpperCase(), new BigDecimal(rateObj.toString()));
        }
        return result;
    }
}
