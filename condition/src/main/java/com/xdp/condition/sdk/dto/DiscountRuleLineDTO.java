package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.DiscountRuleLine;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Dòng áp dụng chiết khấu")
public class DiscountRuleLineDTO extends BaseRuleLineDTO {

    @Schema(description = "Id rule chiết khấu", example = "1001")
    Long discountRuleId;

    @Schema(description = "Loại chiết khấu mặc định", example = "PERCENT", allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE_VALUE"})
    String discountType;

    @Schema(description = "Giá trị chiết khấu mặc định", example = "5")
    BigDecimal discountValue;

    @ArraySchema(schema = @Schema(implementation = RuleLineTierDTO.class))
    List<RuleLineTierDTO> transactionConditions;

    public DiscountRuleLine toEntity() {
        return DiscountRuleLine.builder()
                .id(id)
                .discountRuleId(discountRuleId)
                .applyType(applyType)
                .itemId(itemId)
                .itemCode(itemCode)
                .itemGroupCode(itemGroupCode)
                .transactionConditionType(transactionConditionType)
                .discountType(discountType)
                .discountValue(discountValue)
                .priority(priority)
                .description(description)
                .configs(configs)
                .build();
    }

    public static DiscountRuleLineDTO of(
            DiscountRuleLine entity,
            List<RuleLineTierDTO> transactionConditions
    ) {
        return DiscountRuleLineDTO.builder()
                .id(entity.getId())
                .discountRuleId(entity.getDiscountRuleId())
                .applyType(entity.getApplyType())
                .itemId(entity.getItemId())
                .itemCode(entity.getItemCode())
                .itemGroupCode(entity.getItemGroupCode())
                .transactionConditionType(entity.getTransactionConditionType())
                .discountType(entity.getDiscountType())
                .discountValue(entity.getDiscountValue())
                .priority(entity.getPriority())
                .description(entity.getDescription())
                .configs(entity.getConfigs())
                .transactionConditions(transactionConditions)
                .build();
    }

}