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
 * Lệnh giữ/nhả SO phải có xác nhận thành công của Kho trước khi SO đổi trạng thái.
 * Endpoint thành công không có data; kiểm code của envelope thay vì coi data rỗng là lỗi hoặc nuốt lỗi HTTP.
 * Một request cho toàn bộ dòng, không tự retry lệnh ghi khi timeout vì Kho có thể đã commit.
 * Client đặt tại SO để áp dụng ngay với SDK Inventory hiện hành, không phụ thuộc publish SDK mới.
 */
@Service
@RequiredArgsConstructor
public class SoInventoryReservationClient {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${nspace.service.scm-inv.URL:nothing}")
    private String baseUrl;

    @Value("${nspace.service.scm-inv.key:nothing}")
    private String serviceKey;

    public void reserve(RequestContext context, String soCode, String policy, List<BaseTransactionDTO> lines) {
        execute(context, soCode, policy, lines, false);
    }

    public void release(RequestContext context, String soCode, String policy, List<BaseTransactionDTO> lines) {
        execute(context, soCode, policy, lines, true);
    }

    private void execute(RequestContext context, String soCode, String policy, List<BaseTransactionDTO> lines,
                         boolean cancel) {
        String url = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("item-warehouse-allocation", cancel ? "process-cancel" : "process", "so", policy)
                .toUriString();
        try {
            BaseResponse<Void> response = restClient.post().uri(url).headers(headers -> {
                headers.set("cid", String.valueOf(context.getCompanyId()));
                headers.set("uid", StringUtils.hasText(context.getRequester()) ? context.getRequester() : "system");
                headers.set("key", serviceKey);
                headers.setAcceptLanguageAsLocales(List.of(LocaleContextHolder.getLocale()));
            }).body(lines).retrieve().body(new ParameterizedTypeReference<BaseResponse<Void>>() {});

            if (response == null || response.getCode() == null) {
                throw new BusinessException(ValidationCode.so_inventory_unavailable, soCode);
            }
            if (!BaseState.ResponseCode.SUCCESS.getCode().equals(response.getCode())) {
                if (!StringUtils.hasText(response.getMessage())) {
                    throw new BusinessException(ValidationCode.so_inventory_unavailable, soCode);
                }
                throw new BusinessException(ValidationCode.so_inventory_rejected, soCode, response.getMessage());
            }
        } catch (RestClientResponseException exception) {
            // Chỉ chuyển thông báo nghiệp vụ 4xx; proxy/5xx không được lộ body thô hoặc stack trace.
            if (exception.getStatusCode().is4xxClientError()) {
                try {
                    // RestClientConfig tự tạo RestClientResponseException, không gắn bodyConvertFunction.
                    // Đọc JSON từ bytes bằng mapper của ứng dụng để giữ nguyên chi tiết lỗi Kho, kể cả VI/LO.
                    // getResponseBodyAs() ở đây sẽ ném IllegalStateException và làm SO mất thông báo nghiệp vụ.
                    BaseResponse<?> response = objectMapper.readValue(
                            exception.getResponseBodyAsByteArray(), BaseResponse.class);
                    if (response != null && StringUtils.hasText(response.getMessage())) {
                        throw new BusinessException(ValidationCode.so_inventory_rejected,
                                soCode, response.getMessage());
                    }
                } catch (IOException ignored) {
                    // HTML/JSON sai định dạng: dừng SO bằng thông báo không xác nhận được kết quả Kho.
                }
            }
            throw unavailable(soCode, exception);
        } catch (RestClientException exception) {
            throw unavailable(soCode, exception);
        }
    }

    private BusinessException unavailable(String soCode, RestClientException cause) {
        BusinessException failure = new BusinessException(ValidationCode.so_inventory_unavailable, soCode);
        failure.initCause(cause);
        return failure;
    }
}
