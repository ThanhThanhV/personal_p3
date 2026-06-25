package com.xdp.condition.sdk.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class RunFormulaTestRequest {

    private String expression;
    private List<VariableSpec> variables;
    private Map<String, BigDecimal> sampleValues;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class VariableSpec {
        private String variableCode;
        private String variableType;      // DATA_SOURCE | CONSTANT
        private BigDecimal constantValue;  // Giá trị literal — dùng khi variableType=CONSTANT
    }
}
