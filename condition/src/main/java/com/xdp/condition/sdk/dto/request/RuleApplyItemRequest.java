package com.xdp.condition.sdk.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Item cần tính bảng giá hoặc chiết khấu")
public class RuleApplyItemRequest {

    @Schema(description = "Id hàng hóa", example = "10")
    Long itemId;

    @Schema(description = "Mã hàng hóa", example = "COCA")
    String itemCode;

    @Schema(description = "Id item price", example = "9001")
    Long itemPriceId;

    @Schema(description = "Nhóm hàng hóa", example = "BEVERAGE")
    String itemGroup;

    @Schema(description = "Tiền tệ", example = "VND")
    String currency;

    @Schema(description = "Số lượng", example = "12")
    BigDecimal quantity;

    @Schema(description = "Giá trị tiền", example = "1800000")
    BigDecimal amount;

    @Schema(description = "Giá gốc", example = "150000")
    BigDecimal originalPrice;

}
