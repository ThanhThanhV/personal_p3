package com.xdp.scm_so.sdk.api;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.scm_so.sdk.request.SoTransactionRefPOSearch;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

// scm-po-service gọi client này để tìm dòng SO
// theo item cho field "Đơn bán hàng" (popup Thông tin bổ sung). Endpoint đích: so-transaction/search-for-po
// (SoTransactionController.searchForRefPO / SoTransactionService.searchForRefPO / SoTransactionRepo.searchForRefPO).
@Service
public class SharedSoTransactionAPI extends XDPAbstractApiClient {

    @Value("${nspace.service.scm-so.URL:nothing}")
    private String scmSoServiceURL;

    @Value("${nspace.service.scm-so.key:nothing}")
    private String scmSoServiceKey;

    public SharedSoTransactionAPI(RestClient restClient) {
        super(restClient);
    }

    private HttpHeaders createHeader(RequestContext context) {
        return createDefaultHeaders(context, scmSoServiceKey);
    }

    /**
     * Trả về dòng SO khớp item, chỉ SO header đã duyệt, kèm {@code remainingQuantity} (SL còn phải
     * mua — đã trừ SL bị PO khác phân bổ qua ref_usage). Endpoint đích ({@code search-for-po}) KHÔNG
     * phân trang — trả thẳng List toàn bộ candidate (đúng bản chất use-case: nạp dropdown 1 lần,
     * không phải danh sách UI cần phân trang) — không cần/không có tham số page/size ở đây.
     */
    @SuppressWarnings("unchecked")
    public List<SoTransactionDTO> searchForRefPO(RequestContext context, SoTransactionRefPOSearch search) {
        String URI = UriComponentsBuilder
                .fromUriString(this.scmSoServiceURL)
                .path("/so-transaction/search-for-po")
                .toUriString();

        Object result = exchange(
                URI,
                HttpMethod.POST,
                search,
                createHeader(context),
                new ParameterizedTypeReference<BaseResponse<Object>>() {},
                false
        );

        ObjectMapper objectMapper = new ObjectMapper();
        List<Map<String, Object>> rows = objectMapper.convertValue(result, List.class);
        return rows.stream()
                .map(row -> objectMapper.convertValue(row, SoTransactionDTO.class))
                .toList();
    }

}
