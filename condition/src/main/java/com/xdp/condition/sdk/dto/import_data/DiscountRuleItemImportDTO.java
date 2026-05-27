package com.xdp.condition.sdk.dto.import_data;

import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.model.DiscountRuleItem;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload import dòng chiết khấu")
public class DiscountRuleItemImportDTO {

    @Schema(description = "Id chiết khấu. Có thể truyền qua path nên field này có thể null", example = "1001")
    Long discountRuleId;

    @Schema(description = "Phạm vi áp dụng", example = "ITEM_GROUP", allowableValues = {"ALL", "ITEM_GROUP", "ITEM"})
    String applyType;

    @Schema(description = "Mã nhóm hàng nếu applyType = ITEM_GROUP", example = "FOOD")
    String itemGroup;

    @Schema(description = "Id hàng hóa/giá hàng hóa nếu applyType = ITEM", example = "999")
    Long itemPriceId;

    @Schema(description = "Loại chiết khấu", example = "PERCENT", allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE"})
    String discountType;

    @Schema(description = "Giá trị chiết khấu", example = "5")
    BigDecimal discountValue;

    @Schema(description = "Độ ưu tiên", example = "0")
    Integer priority;

    @Schema(description = "Mô tả", example = "Import chiết khấu FOOD")
    String description;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

    @ArraySchema(schema = @Schema(description = "Danh sách điều kiện bậc thang"))
    List<RuleItemTransactionConditionDTO> transactionConditions;

    public DiscountRuleItem toEntity() {
        return DiscountRuleItem.builder()
                .discountRuleId(discountRuleId)
                .applyType(applyType)
                .itemGroup(itemGroup)
                .itemPriceId(itemPriceId)
                .discountType(discountType)
                .discountValue(discountValue)
                .priority(priority)
                .description(description)
                .configs(configs)
                .build();
    }

}