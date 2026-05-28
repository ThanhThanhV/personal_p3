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
@Schema(description = "Base kết quả apply rule")
public class BaseRuleApplyResponse {

    @Schema(description = "Id hàng hóa", example = "10")
    Long itemId;

    @Schema(description = "Mã hàng hóa", example = "COCA")
    String itemCode;

    @Schema(description = "Id item price", example = "9001")
    Long itemPriceId;

    @Schema(description = "Nhóm hàng hóa", example = "BEVERAGE")
    String itemGroup;

    @Schema(description = "Số lượng", example = "12")
    BigDecimal quantity;

}
