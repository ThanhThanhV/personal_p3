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
            // Kiểm tra xem có phải 404 (KH không có trong CRM) không
            if (is404(e)) {
                log.info("[FR-013] KH accountId={} không tồn tại trong CRM → skip credit check", accountId);
                return Optional.empty();   // PASS — không có hạn mức thì không check
            }
            // Lỗi hệ thống thật (timeout, 5xx) → BLOCK
            log.error("[FR-013] CRM credit-usage error for accountId={}: {}", accountId, e.getMessage());
            throw new CreditCheckException("Không thể kiểm tra hạn mức tín dụng. Vui lòng thử lại. [CRM: " + e.getMessage() + "]");
        }
    }
    private boolean is404(Exception e) {
        // HttpUtils dùng Vert.x. Kiểm tra message hoặc cause chứa "404" / "Not Found"
        String msg = e.getMessage();
        if (msg != null && (msg.contains("404") || msg.toLowerCase().contains("not found"))) {
            return true;
        }
        // Nếu HttpUtils ném ra HttpClientResponseException (hoặc tương đương):
        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause.getMessage() != null
                    && (cause.getMessage().contains("404") || cause.getMessage().toLowerCase().contains("not found"))) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
