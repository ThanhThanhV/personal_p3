package com.xdp.so.intergration;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.HttpUtils;
import com.xdp.scm_inv.sdk.utils.ApplicationConstants;
import com.xdp.scm_inv.sdk.utils.DateUtils;
import com.xdp.so.dto.md.TransactionTypeDto;
import io.vertx.core.json.JsonObject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MasterDataService {

    @Value("${nspace.service.md.url}")
    public String uri;

    @Value("${nspace.service.md.headers}")
    public String headers;

    Map<Long, Map<String, TransactionTypeDto>> transactionTypeMap = new HashMap<>();

    @Getter
    public enum ContextPath {
        TRANSACTION_TYPE("/erp/transaction-type/list?status=1"),
        TRANSACTION_COA("/erp/trans-coa/list-trans-by-code/"),
        CURRENCY("/unit/list?type=currency&status=1"),
        ACCOUNTING("/erp/account/list?status=1"),
        PERIOD_IS_OPEN("/erp/period/check-period-is-open"),
        PERIOD_BY_DATE("/erp/period/get-period-by-date");
        final String path;

        ContextPath(String path) {
            this.path = path;
        }
    }

    public Boolean checkPeriodIsOpen(RequestContext context, String module, Instant instant, boolean isThrow) {
        try {
            ApplicationConstants.MODULE_ID moduleType = ApplicationConstants.MODULE_ID.valueOf(module);

            String url = String.format(
                    "%s%s?moduleId=%d&date=%s",
                    this.uri,
                    ContextPath.PERIOD_IS_OPEN.getPath(),
                    moduleType.getValue(),
                    DateUtils.formatDate(instant, DateUtils.PATTERN_DATE_FORMAT_DMY)
            );

            JsonObject headersJson = new JsonObject(headers)
                    .put("cid", context.getCompanyId())
                    .put("uid", context.getRequester());

            BaseResponse<Boolean> response = HttpUtils.internalGetRequest(url, headersJson, Boolean.class);

            // false = đóng kỳ hoặc API trả null/false
            boolean result = Boolean.TRUE.equals(response.getData());

            if (isThrow && !result) {
                throw new BusinessException(ApplicationConstants.ValidationCode.data_has_closed_period);
            }

            return result;

        } catch (Exception e) {
            log.error("---> Error while checking period open: {}", e.getMessage(), e);

            if (isThrow) {
                // Lỗi API cũng coi là đóng kỳ
                throw new BusinessException(ApplicationConstants.ValidationCode.data_has_closed_period);
            }

            return false; // không throw thì trả đóng kỳ
        }
    }

    public TransactionTypeDto getTransactionType(RequestContext context, String code) {
        Map<String, TransactionTypeDto> result = new ConcurrentHashMap<>();
        if (transactionTypeMap.containsKey(context.getCompanyId())) {
            result = transactionTypeMap.get(context.getCompanyId());
        } else {
            result = fetchTransactionType(context);
        }
        if (result != null && result.containsKey(code)) {
            return result.get(code);
        }
        return null;
    }

    private Map<String, TransactionTypeDto> fetchTransactionType(RequestContext requestContext) {
        try {
            Map<String, TransactionTypeDto> results = new ConcurrentHashMap<>();
            String url = this.uri + ContextPath.TRANSACTION_TYPE.getPath();
            JsonObject headerRequest = new JsonObject(headers);
            headerRequest.put("cid", requestContext.getCompanyId());
            headerRequest.put("uid", requestContext.getRequester());
            BaseResponse<?> baseResponse = HttpUtils.internalGetRequest(url, headerRequest, List.class);
            if (baseResponse.isSuccess()) {
                List<Map<String, Object>> data = (List) baseResponse.getData();
                if (data != null && !data.isEmpty()) {
                    List<TransactionTypeDto> transactionTypes = TransactionTypeDto.of(data);
                    results = transactionTypes.stream().collect(Collectors.toMap(TransactionTypeDto::getCode, item -> item));
                    transactionTypeMap.put(requestContext.getCompanyId(), results);
                    return results;
                }
                return null;
            } else {
                throw new Exception(baseResponse.getMessage());
            }
        } catch (Exception ex) {
            log.error("Error when get from master data: {}", ex.getMessage());
        }
        return null;
    }

    public JsonObject fetchPeriod(RequestContext context, Instant date) throws Exception {
        String url = this.uri + ContextPath.PERIOD_BY_DATE.getPath();
        JsonObject headerRequest = new JsonObject(headers);
        headerRequest.put("cid", context.getCompanyId());
        headerRequest.put("uid", context.getRequester());
        JsonObject payload = new JsonObject();
        payload.put("periodDate", date);
        HttpEntity<?> httpEntity = HttpUtils.createRequestEntity(HttpMethod.POST, HttpUtils.of(headerRequest), payload);
        BaseResponse<?> baseResponse = HttpUtils.internalRequest(url, HttpMethod.POST, httpEntity, Map.class);
        if (baseResponse.isSuccess()) {
            return JsonObject.mapFrom(baseResponse.getData());
        }
        return null;
    }

}
