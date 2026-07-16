package com.xdp.so.dto.crm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Thông tin sử dụng hạn mức tín dụng từ CRM")
public class CreditUsageDTO {

    @Schema(description = "ID tài khoản khách hàng")
    private Long accountId;

    @Schema(description = "Có bật kiểm tra hạn mức tín dụng không")
    private Boolean checkCreditLimit;

    @Schema(description = "Hạn mức tín dụng còn lại")
    private BigDecimal remainingCredit;

    @JsonProperty("creditCurrencyCode")
    @Schema(description = "Mã tiền tệ của hạn mức")
    private String currencyCode;

    @Schema(description = "Quy trình xử lý khi vượt hạn mức")
    private String creditOverPolicy;

}
