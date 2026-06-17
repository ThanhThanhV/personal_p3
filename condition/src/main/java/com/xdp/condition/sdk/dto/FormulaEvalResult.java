package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.dto.RunFormulaTestResponse.FormulaError;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class FormulaEvalResult {

    private boolean valid;
    private String expression;
    private String expressionNormalized;
    private List<String> detectedVariables;
    private Map<String, BigDecimal> resolvedValues;
    private BigDecimal result;
    private List<FormulaError> errors;
}
