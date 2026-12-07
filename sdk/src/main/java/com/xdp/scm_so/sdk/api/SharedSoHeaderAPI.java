package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.scm_so.sdk.dto.SoOpenDemandDTO;
import com.xdp.scm_so.sdk.dto.SoResponse;
import com.xdp.scm_so.sdk.request.SoHeaderSearch;
import com.xdp.scm_so.sdk.request.SoOpenDemandSearch;
import com.xdp.scm_so.sdk.request.SoRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@Service
public class SharedSoHeaderAPI extends XDPAbstractApiClient {

    private static final int HTTP_UNPROCESSABLE = 422;

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedSoHeaderAPI(RestClient restClient) {
        super(restClient);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    public SoHeaderDTO getByCode(RequestContext context, String code) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .pathSegment("so-header", "get-by-code", code)
                .toUriString();

        Object result = exchange(
                URI,
                HttpMethod.GET,
                null,
                createHeader(context),
                new ParameterizedTypeReference<BaseResponse<Object>>() {},
                false
        );
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.convertValue(result, SoHeaderDTO.class);
    }

    public List<SoHeaderDTO> getByCodes(RequestContext context, Set<String> codes) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/get-by-codes")
                .toUriString();

        List<Object> result = exchange(
                URI,
                HttpMethod.POST,
                codes,
                createHeader(context),
                new ParameterizedTypeReference<BaseResponse<List<Object>>>() {},
                false
        );
        ObjectMapper objectMapper = new ObjectMapper();
        return result.stream()
                .map(item -> objectMapper.convertValue(item, SoHeaderDTO.class))
                .toList();
    }

    /**
     * Tạo SO (gọi {@code POST /so-header/create}) cho các phân hệ khác.
     * SO tạo ra ở trạng thái Khởi tạo / nháp (status = 5), giống tạo trên màn hình.
     * <ul>
     *   <li>Thành công / lỗi dòng hàng / WARNING hạn mức: trả về {@link SoResponse} (HTTP 200).</li>
     *   <li>BLOCK hạn mức tín dụng (HTTP 422): KHÔNG ném lỗi, trả {@link SoResponse} với
     *       {@code creditCheckStatus = BLOCK} + {@code blockReason} để caller tự xử lý.</li>
     *   <li>Lỗi khác: ném {@link RuntimeException} kèm message từ scm-so-service.</li>
     * </ul>
     * Dùng {@link SoResponse#isSuccess()} để kiểm tra SO đã được lưu.
     */
    public SoResponse createV2(RequestContext context, SoRequest request) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/create")
                .toUriString();

        try {
            BaseResponse<SoResponse> base = restClient
                    .post()
                    .uri(URI)
                    .headers(h -> h.addAll(createHeader(context)))
                    .body(request)
                    .retrieve()
                    .body(new ParameterizedTypeReference<BaseResponse<SoResponse>>() {});
            return base == null ? null : base.getData();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == HTTP_UNPROCESSABLE) {
                // FR-013 BLOCK: body là SoResponse trực tiếp (không bọc BaseResponse)
                return e.getResponseBodyAs(SoResponse.class);
            }
            logError(URI, e);
            throw new RuntimeException(getErrorMessage(e.getMessage()), e);
        } catch (Exception e) {
            logError(URI, e);
            throw new RuntimeException(getErrorMessage(e.getMessage()), e);
        }
    }

    /** Kiểm tra SO trước khi lưu; HTTP 422 trả SoResponse BLOCK trực tiếp. */
    public SoResponse validateSo(RequestContext context, SoRequest request) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/validate")
                .toUriString();

        try {
            BaseResponse<SoResponse> base = restClient
                    .post()
                    .uri(URI)
                    .headers(h -> h.addAll(createHeader(context)))
                    .body(request)
                    .retrieve()
                    .body(new ParameterizedTypeReference<BaseResponse<SoResponse>>() {});
            return base == null ? null : base.getData();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == HTTP_UNPROCESSABLE) {
                return e.getResponseBodyAs(SoResponse.class);
            }
            logError(URI, e);
            throw new RuntimeException(getErrorMessage(e.getMessage()), e);
        } catch (Exception e) {
            logError(URI, e);
            throw new RuntimeException(getErrorMessage(e.getMessage()), e);
        }
    }

    public List<SoHeaderDTO> searchWithDetails(RequestContext context, SoHeaderSearch search) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/search-with-details")
                .toUriString();

        return exchange(URI, HttpMethod.POST, search, createHeader(context), new ParameterizedTypeReference<>() {
                }, false
        );
    }


    /**
     * Nhu cầu SO còn phải giao (MRP) - {@code POST /so-header/shared/open-demand}: dòng SO đã duyệt, chưa đóng,
     * openQty = SL − SL đã xuất kho (GI) qua DO, theo đơn vị dòng SO.
     */
    public List<SoOpenDemandDTO> findOpenDemand(RequestContext context, SoOpenDemandSearch search) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-header/shared/open-demand")
                .toUriString();

        // Gọi nghiêm ngặt: MRP phải phân biệt được "scm-so lỗi" với "không có SO" (exchange(..., false) trả null cho cả hai,
        // exchange(..., true) lại ném lỗi khi data = []). Lỗi kết nối / phản hồi không thành công -> ném RuntimeException.
        BaseResponse<List<Object>> base;
        try {
            HttpHeaders headers = createHeader(context);
            base = restClient.method(HttpMethod.POST)
                    .uri(URI)
                    .headers(h -> h.addAll(headers))
                    .body(search == null ? new SoOpenDemandSearch() : search)
                    .retrieve()
                    .body(new ParameterizedTypeReference<BaseResponse<List<Object>>>() {});
        } catch (Exception e) {
            throw new RuntimeException("scm-so open-demand: " + e.getMessage(), e);
        }
        if (base == null || !base.isSuccess()) {
            throw new RuntimeException("scm-so open-demand: " + (base == null ? "empty response" : base.getCode() + " " + base.getMessage()));
        }
        if (base.getData() == null) {
            return List.of();
        }
        ObjectMapper objectMapper = new ObjectMapper();
        return base.getData().stream()
                .map(item -> objectMapper.convertValue(item, SoOpenDemandDTO.class))
                .toList();
    }

}
