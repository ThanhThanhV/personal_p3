package com.xdp.so.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.SoHeaderDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phản hồi thông tin khi lưu đơn bán hàng")
public class SoResponse extends BaseResponse<SoHeaderDTO, InfoResponse> {

    @Schema(description = "Trạng thái kiểm tra tín dụng (WARNING / BLOCK)")
    String creditCheckStatus;

    @Schema(description = "Giá trị đơn hàng quy đổi")
    BigDecimal convertedValue;

    @Schema(description = "Hạn mức tín dụng còn lại")
    BigDecimal remainingCredit;

    @Schema(description = "Số tiền vượt hạn mức")
    BigDecimal overLimitAmount;

    @Schema(description = "Đơn vị tiền tệ của hạn mức")
    String creditLimitCurrency;

    @Schema(description = "Lý do chặn đơn hàng (chỉ có khi BLOCK)")
    String blockReason;

    @SuppressWarnings("unchecked")
    public SoResponse buildCreditWarning(CreditCheckResult result) {
        this.creditCheckStatus = "WARNING";
        this.convertedValue = result.getConvertedValue();
        this.remainingCredit = result.getRemainingCredit();
        this.overLimitAmount = result.getOverLimitAmount();
        this.creditLimitCurrency = result.getCreditLimitCurrency();
        return this;
    }

    public SoResponse buildCreditBlock(CreditCheckResult result) {
        this.creditCheckStatus = "BLOCK";
        this.convertedValue = result.getConvertedValue();
        this.remainingCredit = result.getRemainingCredit();
        this.overLimitAmount = result.getOverLimitAmount();
        this.creditLimitCurrency = result.getCreditLimitCurrency();
        this.blockReason = result.getBlockReason();
        return this;
    }

}