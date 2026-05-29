package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PriceRuleLine;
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
@Schema(description = "Dòng áp dụng bảng giá")
public class PriceRuleLineDTO extends BaseRuleLineDTO {

    @Schema(description = "Id bảng giá", example = "1001")
    Long priceRuleId;

    @Schema(
            description = "Loại giá mặc định",
            example = "FIX_PRICE",
            allowableValues = {
                    "PRICE_LIST",
                    "FIX_PRICE",
                    "FIX_PRICE_VALUE",
                    "PERCENT",
                    "AMOUNT"
            }
    )
    String priceType;

    @Schema(description = "Giá trị giá mặc định", example = "120000")
    BigDecimal priceValue;

    @ArraySchema(schema = @Schema(implementation = RuleLineTierDTO.class))
    List<RuleLineTierDTO> transactionConditions;

    public PriceRuleLine toEntity() {
        return PriceRuleLine.builder()
                .id(id)
                .priceRuleId(priceRuleId)
                .applyType(applyType)
                .itemId(itemId)
                .itemCode(itemCode)
                .itemGroupCode(itemGroupCode)
                .transactionConditionType(transactionConditionType)
                .priceType(priceType)
                .priceValue(priceValue)
                .priority(priority)
                .description(description)
                .configs(configs)
                .build();
    }

    public static PriceRuleLineDTO of(
            PriceRuleLine entity,
            List<RuleLineTierDTO> transactionConditions
    ) {
        return PriceRuleLineDTO.builder()
                .id(entity.getId())
                .priceRuleId(entity.getPriceRuleId())
                .applyType(entity.getApplyType())
                .itemId(entity.getItemId())
                .itemCode(entity.getItemCode())
                .itemGroupCode(entity.getItemGroupCode())
                .transactionConditionType(entity.getTransactionConditionType())
                .priceType(entity.getPriceType())
                .priceValue(entity.getPriceValue())
                .priority(entity.getPriority())
                .description(entity.getDescription())
                .configs(entity.getConfigs())
                .transactionConditions(transactionConditions)
                .build();
    }

}