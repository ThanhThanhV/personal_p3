package com.xdp.so.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.SoHeaderDTO;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoResponse extends BaseResponse<SoHeaderDTO, InfoResponse> {

    // FR-013: kết quả credit warning, null nếu không phải WARNING response
    String creditCheckStatus;
    BigDecimal convertedValue;
    BigDecimal remainingCredit;
    BigDecimal overLimitAmount;
    String creditLimitCurrency;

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
        return this;
    }
}