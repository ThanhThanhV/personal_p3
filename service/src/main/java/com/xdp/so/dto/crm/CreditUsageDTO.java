package com.xdp.so.dto.crm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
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
    private Boolean checkCreditLimit;
    private BigDecimal remainingCredit;
    @JsonProperty("creditCurrencyCode")
    private String currencyCode;          // CRM field: creditCurrencyCode
    private String creditOverPolicy;
}
