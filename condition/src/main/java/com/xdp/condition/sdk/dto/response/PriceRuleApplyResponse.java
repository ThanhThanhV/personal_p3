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
@Schema(description = "Kết quả áp bảng giá")
public class PriceRuleApplyResponse extends BaseRuleApplyResponse {

    @Schema(description = "Id bản ghi giá hàng hóa được chọn từ item_price", example = "9001")
    Long itemPriceId;

    @Schema(description = "Giá gốc", example = "150000")
    BigDecimal basePrice;

    @Schema(description = "Số tiền được áp dụng", example = "50000")
    BigDecimal priceAmount;

    @Schema(description = "Giá sau áp bảng giá", example = "100000")
    BigDecimal finalPrice;

    @Schema(description = "Id bảng giá", example = "1001")
    Long priceRuleId;

    @Schema(description = "Mã bảng giá", example = "PRICE_HN_VIP")
    String priceRuleCode;

    @Schema(description = "Tên bảng giá")
    String priceRuleName;

    @Schema(description = "Id dòng bảng giá", example = "5001")
    Long priceRuleLineId;

    @Schema(
            description = "Loại giá",
            example = "FIX_PRICE",
            allowableValues = {
                    "FIX_PRICE",
                    "FIX_PRICE_VALUE",
                    "PERCENT",
                    "AMOUNT"
            }
    )
    String priceType;

    @Schema(description = "Giá trị áp dụng", example = "140000")
    BigDecimal priceValue;

    @Schema(description = "Nguồn giá", example = "PRICE_RULE", allowableValues = {"PRICE_RULE", "ITEM_PRICE"})
    String priceSource;

    @Schema(
            description = """
                    Trạng thái tìm thấy giá gốc.
                    true:
                        - Tìm thấy trong item_price
                        - Hoặc request truyền originalPrice
                    false:
                        - Không tìm thấy giá trong item_price
                        - Giá gốc mặc định = 0
                    """,
            example = "true"
    )
    Boolean priceFound;

    @Schema(description = "Thông tin giá nền lấy từ item_price, backend tự set")
    ItemPriceLookupResponse itemPrice;

}
