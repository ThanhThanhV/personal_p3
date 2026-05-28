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

    @Schema(description = "Giá trị trước giảm", example = "1800000")
    BigDecimal baseAmount;

    @Schema(description = "Tiền giảm", example = "90000")
    BigDecimal discountAmount;

    @Schema(description = "Giá trị sau giảm", example = "1710000")
    BigDecimal finalAmount;

    @Schema(description = "Id rule", example = "2001")
    Long discountRuleId;

    @Schema(description = "Mã chiết khấu", example = "DISC_VIP")
    String discountRuleCode;

    @Schema(description = "Tên chiết khấu")
    String discountRuleName;

    @Schema(description = "Id dòng chiết khấu", example = "6001")
    Long discountRuleItemId;

    @Schema(
            description = "Loại chiết khấu",
            example = "PERCENT",
            allowableValues = {
                    "PERCENT",
                    "AMOUNT",
                    "FIX_PRICE",
                    "FIX_PRICE_VALUE"
            }
    )
    String discountType;

    @Schema(description = "Giá trị chiết khấu", example = "5")
    BigDecimal discountValue;

}
