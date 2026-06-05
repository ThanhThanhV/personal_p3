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

    @Schema(description = "Id hàng hóa", example = "643887527765760")
    Long itemId;

    @Schema(description = "Mã hàng hóa", example = "IP_ZIMJI_002")
    String itemCode;

    @Schema(description = "Mã nhóm hàng", example = "CANDY")
    String itemGroupCode;

    @Schema(description = "Số lượng", example = "20")
    BigDecimal quantity;

    @Schema(description = "Số tiền trước chiết khấu", example = "1000000")
    BigDecimal baseAmount;

    @Schema(description = "Số tiền chiết khấu", example = "50000")
    BigDecimal discountAmount;

    @Schema(description = "Số tiền sau chiết khấu", example = "950000")
    BigDecimal finalAmount;

    @Schema(description = "Tổng số tiền sau chiết khấu", example = "950000 * 20")
    BigDecimal totalAmount;

    @Schema(description = "Id rule chiết khấu", example = "644506459016704")
    Long discountRuleId;

    @Schema(description = "Mã rule chiết khấu", example = "ZimJi_01")
    String discountRuleCode;

    @Schema(description = "Tên rule chiết khấu", example = "ZimJi")
    String discountRuleName;

    @Schema(description = "Id dòng rule chiết khấu", example = "646372026739968")
    Long discountRuleLineId;

    @Schema(
            description = "Loại chiết khấu: PERCENT là %, AMOUNT là số tiền, FIX_PRICE_VALUE là giá trị sau chiết khấu cố định",
            example = "PERCENT",
            allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE_VALUE"}
    )
    String discountType;

    @Schema(description = "Giá trị chiết khấu theo discountType", example = "5")
    BigDecimal discountValue;

}
