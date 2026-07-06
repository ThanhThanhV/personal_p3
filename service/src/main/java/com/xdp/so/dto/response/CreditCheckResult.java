package com.xdp.so.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Kết quả kiểm tra hạn mức tín dụng (FR-013).
 */
@Data
@Builder
public class CreditCheckResult {

    public enum Status { PASS, WARNING, BLOCK }

    private Status status;
    private BigDecimal convertedValue;
    private BigDecimal remainingCredit;
    private BigDecimal overLimitAmount;     // null khi PASS
    private String creditLimitCurrency;
    private String blockReason;             // null khi PASS/WARNING

    public static CreditCheckResult pass() {
        return CreditCheckResult.builder().status(Status.PASS).build();
    }

    public static CreditCheckResult warning(BigDecimal converted, BigDecimal remaining, String currency) {
        return CreditCheckResult.builder()
                .status(Status.WARNING)
                .convertedValue(converted)
                .remainingCredit(remaining)
                .overLimitAmount(converted.subtract(remaining))
                .creditLimitCurrency(currency)
                .build();
    }

    public static CreditCheckResult block(BigDecimal converted, BigDecimal remaining, String currency, String reason) {
        return CreditCheckResult.builder()
                .status(Status.BLOCK)
                .convertedValue(converted)
                .remainingCredit(remaining)
                .overLimitAmount(converted != null && remaining != null ? converted.subtract(remaining) : null)
                .creditLimitCurrency(currency)
                .blockReason(reason)
                .build();
    }

    public static CreditCheckResult blockReason(String reason) {
        return CreditCheckResult.builder()
                .status(Status.BLOCK)
                .blockReason(reason)
                .build();
    }
}
