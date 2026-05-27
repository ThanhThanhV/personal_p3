package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PriceRuleItem;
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
@Schema(description = "Dòng áp dụng bảng giá")
public class PriceRuleItemDTO {

    @Schema(description = "Id", example = "3001")
    Long id;

    @Schema(description = "Id price rule", example = "1001")
    Long priceRuleId;

    @Schema(description = "Phạm vi áp dụng", example = "ITEM", allowableValues = {"ALL", "ITEM_GROUP", "ITEM"})
    String applyType;

    @Schema(description = "Mã nhóm hàng nếu applyType = ITEM_GROUP", example = "FOOD")
    String itemGroup;

    @Schema(description = "Id item price nếu applyType = ITEM", example = "999")
    Long itemPriceId;

    @Schema(description = "Loại giá", example = "FIX_PRICE", allowableValues = {"FIX_PRICE", "PRICE_LIST", "FORMULA"})
    String priceType;

    @Schema(description = "Giá trị giá", example = "150000")
    BigDecimal priceValue;

    @Schema(description = "Độ ưu tiên", example = "0")
    Integer priority;

    @Schema(description = "Mô tả", example = "Giá riêng cho Coca")
    String description;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

    @ArraySchema(schema = @Schema(description = "Danh sách điều kiện bậc thang"))
    List<RuleItemTransactionConditionDTO> transactionConditions;

    public PriceRuleItem toEntity() {
        return PriceRuleItem.builder()
                .id(id)
                .priceRuleId(priceRuleId)
                .applyType(applyType)
                .itemGroup(itemGroup)
                .itemPriceId(itemPriceId)
                .priceType(priceType)
                .priceValue(priceValue)
                .priority(priority)
                .description(description)
                .configs(configs)
                .build();
    }

    public static PriceRuleItemDTO of(
            PriceRuleItem entity,
            List<RuleItemTransactionConditionDTO> transactionConditions
    ) {
        return PriceRuleItemDTO.builder()
                .id(entity.getId())
                .priceRuleId(entity.getPriceRuleId())
                .applyType(entity.getApplyType())
                .itemGroup(entity.getItemGroup())
                .itemPriceId(entity.getItemPriceId())
                .priceType(entity.getPriceType())
                .priceValue(entity.getPriceValue())
                .priority(entity.getPriority())
                .description(entity.getDescription())
                .configs(entity.getConfigs())
                .transactionConditions(transactionConditions)
                .build();
    }

}