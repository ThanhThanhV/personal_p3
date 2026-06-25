package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricingFormulaVariable;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PricingFormulaVariableDTO {

    private Long id;
    private String formulaCode;
    private String variableCode;
    /** Tên hiển thị của biến. */
    private String variableName;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.VariableType */
    private String variableType;
    private String sourceCode;
    private String valueField;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.AggregateType */
    private String aggregateType;
    /** Giá trị literal — dùng khi variableType=CONSTANT. */
    private BigDecimal constantValue;

    private String description;

    public static PricingFormulaVariableDTO fromEntity(PricingFormulaVariable entity) {
        return PricingFormulaVariableDTO.builder()
                .id(entity.getId())
                .formulaCode(entity.getFormulaCode())
                .variableCode(entity.getVariableCode())
                .variableName(entity.getVariableName())
                .variableType(entity.getVariableType())
                .sourceCode(entity.getSourceCode())
                .valueField(entity.getValueField())
                .aggregateType(entity.getAggregateType())
                .constantValue(entity.getConstantValue())
                .description(entity.getDescription())
                .build();
    }
}
