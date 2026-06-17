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
public class RunFormulaTestResponse {

    private boolean valid;
    private String expression;
    private String expressionNormalized;
    private List<String> detectedVariables;
    private Map<String, BigDecimal> resolvedValues;
    private BigDecimal previewResult;
    private List<FormulaError> errors;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class FormulaError {
        private String code;
        private String message;
        private String token;
        private Integer startPosition;
        private Integer endPosition;

        public FormulaError(String code, String message, String token) {
            this.code = code;
            this.message = message;
            this.token = token;
        }

        public FormulaError(String code, String message, String token,
                            Integer startPosition, Integer endPosition) {
            this.code = code;
            this.message = message;
            this.token = token;
            this.startPosition = startPosition;
            this.endPosition = endPosition;
        }
    }
}
