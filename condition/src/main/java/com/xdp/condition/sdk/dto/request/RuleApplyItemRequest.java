package com.xdp.condition.sdk.dto.request;

import com.xdp.condition.sdk.dto.response.ItemPriceLookupResponse;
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

    @Schema(description = "Mã hàng hóa", example = "KEO_DUA")
    String itemCode;

    /*@Schema(description = "Id bản ghi giá hàng hóa được chọn từ item_price", example = "9001")
    Long itemPriceId;*/

    @Schema(description = "Mã nhóm hàng", example = "CANDY")
    String itemGroupCode;

    @Schema(description = "Tiền tệ", example = "VND")
    String currency;

    @Schema(description = "Số lượng", example = "20")
    BigDecimal quantity;

    @Schema(description = "Số tiền", example = "1000000")
    BigDecimal amount;

    @Schema(description = "Giá gốc truyền từ SO line. Null thì lấy ItemPrice", example = "50000")
    BigDecimal originalPrice;

    @Schema(description = "Thông tin giá nền lấy từ item_price, backend tự set")
    ItemPriceLookupResponse itemPrice;

}