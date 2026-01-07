package com.xdp.condition.sdk.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class EvaluationResult {
    private Long ruleConditionId;
    private boolean passed;
    private int score;
    private String expression;
    private List<EvaluationResult> childResults;
    private String errorMessage;

    public static EvaluationResult failed(Long ruleConditionId, String errorMessage) {
        return EvaluationResult.builder()
                .ruleConditionId(ruleConditionId)
                .passed(false)
                .score(0)
                .errorMessage(errorMessage)
                .build();
    }
}
