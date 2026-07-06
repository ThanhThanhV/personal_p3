package com.xdp.so.intergration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.HttpUtils;
import com.xdp.so.dto.crm.CreditUsageDTO;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Client gọi CRM để lấy thông tin hạn mức tín dụng KH.
 * Endpoint: GET {crm.url}/account/{accountId}/credit-usage
 * FR-013 — TASK-005888.
 */
@Service
@Slf4j
public class CrmCreditClient {

    @Value("${nspace.service.crm.url}")
    private String crmUrl;

    @Value("${nspace.service.crm.headers}")
    private String crmHeaders;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Lấy thông tin hạn mức tín dụng KH từ CRM.
     * Trả Optional.empty() nếu CRM không có data (data=null).
     * Ném CreditCheckException nếu timeout hoặc lỗi kết nối.
     */
    public Optional<CreditUsageDTO> getCreditUsage(RequestContext ctx, Long accountId) {
        try {
            String url = crmUrl + "/account/" + accountId + "/credit-usage";
            JsonObject headers = new JsonObject(crmHeaders)
                    .put("cid", ctx.getCompanyId())
                    .put("uid", ctx.getRequester());

            BaseResponse<?> response = HttpUtils.internalGetRequest(url, headers, CreditUsageDTO.class);

            if (!response.isSuccess() || response.getData() == null) {
                log.warn("[FR-013] CRM credit-usage returned no data for accountId={}", accountId);
                return Optional.empty();
            }

            CreditUsageDTO dto = objectMapper.convertValue(response.getData(), CreditUsageDTO.class);
            return Optional.of(dto);

        } catch (Exception e) {
            log.error("[FR-013] CRM credit-usage error for accountId={}: {}", accountId, e.getMessage());
            // TODO OD-006: fail-close (throw) hay fail-open (return empty, cho tạo SO)?
            // Hiện tại: fail-close — cần confirm với Tech Lead / Finance trước khi go-live.
            throw new CreditCheckException("Không thể kiểm tra hạn mức tín dụng. Vui lòng thử lại. [CRM: " + e.getMessage() + "]");
        }
    }
}
