package com.xdp.so.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@Schema(description = "Kết quả kiểm tra hạn mức tín dụng tài khoản khách hàng")
public class CreditCheckResult {

    @Schema(description = "Trạng thái kiểm tra tín dụng")
    public enum Status { 
        @Schema(description = "Vượt qua kiểm tra")
        PASS, 
        
        @Schema(description = "Cảnh báo vượt hạn mức")
        WARNING, 
        
        @Schema(description = "Chặn do vượt hạn mức")
        BLOCK 
    }

    @Schema(description = "Trạng thái tín dụng (PASS, WARNING, BLOCK)")
    private Status status;

    @Schema(description = "Giá trị đơn hàng quy đổi")
    private BigDecimal convertedValue;

    @Schema(description = "Hạn mức tín dụng còn lại")
    private BigDecimal remainingCredit;

    @Schema(description = "Số tiền vượt quá hạn mức")
    private BigDecimal overLimitAmount;

    @Schema(description = "Mã tiền tệ của hạn mức")
    private String creditLimitCurrency;

    @Schema(description = "Lý do chặn đơn hàng")
    private String blockReason;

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
