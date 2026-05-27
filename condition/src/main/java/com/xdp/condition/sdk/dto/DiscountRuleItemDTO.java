package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.DiscountRuleItem;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Dòng áp dụng chiết khấu")
public class DiscountRuleItemDTO {

    @Schema(description = "Id", example = "4001")
    Long id;

    @Schema(description = "Id discount rule", example = "1001")
    Long discountRuleId;

    @Schema(description = "Phạm vi áp dụng", example = "ITEM_GROUP", allowableValues = {"ALL", "ITEM_GROUP", "ITEM"})
    String applyType;

    @Schema(description = "Mã nhóm hàng nếu applyType = ITEM_GROUP", example = "FOOD")
    String itemGroup;

    @Schema(description = "Id item price nếu applyType = ITEM", example = "999")
    Long itemPriceId;

    @Schema(description = "Loại chiết khấu", example = "PERCENT", allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE"})
    String discountType;

    @Schema(description = "Giá trị chiết khấu", example = "5")
    BigDecimal discountValue;

    @Schema(description = "Độ ưu tiên", example = "0")
    Integer priority;

    @Schema(description = "Mô tả", example = "Chiết khấu nhóm hàng FOOD")
    String description;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

    @ArraySchema(schema = @Schema(description = "Danh sách điều kiện bậc thang"))
    List<RuleItemTransactionConditionDTO> transactionConditions;

    public DiscountRuleItem toEntity() {
        return DiscountRuleItem.builder()
                .id(id)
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

    public static DiscountRuleItemDTO of(
            DiscountRuleItem entity,
            List<RuleItemTransactionConditionDTO> transactionConditions
    ) {
        return DiscountRuleItemDTO.builder()
                .id(entity.getId())
                .discountRuleId(entity.getDiscountRuleId())
                .applyType(entity.getApplyType())
                .itemGroup(entity.getItemGroup())
                .itemPriceId(entity.getItemPriceId())
                .discountType(entity.getDiscountType())
                .discountValue(entity.getDiscountValue())
                .priority(entity.getPriority())
                .description(entity.getDescription())
                .configs(entity.getConfigs())
                .transactionConditions(transactionConditions)
                .build();
    }

}