package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricingFormulaVariable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PricingFormulaVariableDTO {

    private Long id;
    private String formulaCode;
    private String variableCode;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.VariableType */
    private String variableType;
    private String sourceCode;
    private String valueField;
    private String joinKeys;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.AggregateType */
    private String aggregateType;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.MissingStrategy */
    private String missingStrategy;
    private String defaultValue;

    public static PricingFormulaVariableDTO fromEntity(PricingFormulaVariable entity) {
        return PricingFormulaVariableDTO.builder()
                .id(entity.getId())
                .formulaCode(entity.getFormulaCode())
                .variableCode(entity.getVariableCode())
                .variableType(entity.getVariableType())
                .sourceCode(entity.getSourceCode())
                .valueField(entity.getValueField())
                .joinKeys(entity.getJoinKeys())
                .aggregateType(entity.getAggregateType())
                .missingStrategy(entity.getMissingStrategy())
                .defaultValue(entity.getDefaultValue())
                .build();
    }
}
