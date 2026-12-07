package com.xdp.so.intergration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.BaseState;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.List;

/**
 * Client gọi Kho để thực hiện giữ/nhả hàng cho Đơn giao hàng (DO).
 * Reserve DO: POST /item-warehouse-allocation/process/do
 * Release/Cancel DO: POST /item-warehouse-allocation/process-cancel/do
 */
@Service
@RequiredArgsConstructor
public class DoInventoryReservationClient {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${nspace.service.scm-inv.URL:nothing}")
    private String baseUrl;

    @Value("${nspace.service.scm-inv.key:nothing}")
    private String serviceKey;

    public void reserve(RequestContext context, String doCode, List<BaseTransactionDTO> lines) {
        execute(context, doCode, lines, false);
    }

    public void release(RequestContext context, String doCode, List<BaseTransactionDTO> lines) {
        execute(context, doCode, lines, true);
    }

    private void execute(RequestContext context, String doCode, List<BaseTransactionDTO> lines, boolean cancel) {
        String url = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("item-warehouse-allocation", cancel ? "process-cancel" : "process", "do")
                .toUriString();
        try {
            BaseResponse<Void> response = restClient.post().uri(url).headers(headers -> {
                headers.set("cid", String.valueOf(context.getCompanyId()));
                headers.set("uid", StringUtils.hasText(context.getRequester()) ? context.getRequester() : "system");
                headers.set("key", serviceKey);
                headers.setAcceptLanguageAsLocales(List.of(LocaleContextHolder.getLocale()));
            }).body(lines).retrieve().body(new ParameterizedTypeReference<BaseResponse<Void>>() {});

            if (response == null || response.getCode() == null) {
                throw new BusinessException(ValidationCode.do_inventory_unavailable, doCode);
            }
            if (!BaseState.ResponseCode.SUCCESS.getCode().equals(response.getCode())) {
                if (!StringUtils.hasText(response.getMessage())) {
                    throw new BusinessException(ValidationCode.do_inventory_unavailable, doCode);
                }
                throw new BusinessException(ValidationCode.do_inventory_rejected, doCode, response.getMessage());
            }
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().is4xxClientError()) {
                try {
                    BaseResponse<?> response = objectMapper.readValue(
                            exception.getResponseBodyAsByteArray(), BaseResponse.class);
                    if (response != null && StringUtils.hasText(response.getMessage())) {
                        throw new BusinessException(ValidationCode.do_inventory_rejected,
                                doCode, response.getMessage());
                    }
                } catch (IOException ignored) {
                }
            }
            throw unavailable(doCode, exception);
        } catch (RestClientException exception) {
            throw unavailable(doCode, exception);
        }
    }

    private BusinessException unavailable(String doCode, RestClientException cause) {
        BusinessException failure = new BusinessException(ValidationCode.do_inventory_unavailable, doCode);
        failure.initCause(cause);
        return failure;
    }
}

