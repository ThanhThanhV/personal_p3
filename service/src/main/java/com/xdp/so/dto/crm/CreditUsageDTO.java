package com.xdp.so.dto.crm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response từ CRM: GET /crm/md-service-v3/account/{accountId}/credit-usage
 * FR-013 — Credit Limit Check khi Lưu SO.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreditUsageDTO {
    private Long accountId;
    private Boolean checkCreditLimit;     // true = bật kiểm tra hạn mức
    private BigDecimal remainingCredit;   // hạn mức còn lại (CRM đã tính sẵn)
    private String currencyCode;          // tiền tệ hạn mức (VD: "VND", "USD")
    private String creditOverPolicy;      // "WARNING" | "BLOCK"
}
