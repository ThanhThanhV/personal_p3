package com.xdp.condition.sdk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Kết quả áp chiết khấu")
public class DiscountRuleApplyResponse extends BaseRuleApplyResponse {

    @Schema(description = "Số tiền trước giảm", example = "1000000")
    BigDecimal baseAmount;

    @Schema(description = "Số tiền giảm", example = "100000")
    BigDecimal discountAmount;

    @Schema(description = "Số tiền sau giảm", example = "900000")
    BigDecimal finalAmount;

    @Schema(description = "Id rule chiết khấu", example = "1001")
    Long discountRuleId;

    @Schema(description = "Mã rule chiết khấu", example = "DISC_HN_VIP")
    String discountRuleCode;

    @Schema(description = "Tên rule chiết khấu", example = "Chiết khấu VIP Hà Nội")
    String discountRuleName;

    @Schema(description = "Id dòng chiết khấu", example = "6001")
    Long discountRuleLineId;

    @Schema(description = "Loại chiết khấu", example = "PERCENT", allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE_VALUE"})
    String discountType;

    @Schema(description = "Giá trị chiết khấu", example = "10")
    BigDecimal discountValue;

}
