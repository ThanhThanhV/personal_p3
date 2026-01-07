package com.xdp.condition.sdk.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class EvaluationResult {
    private Long conditionId;
    private boolean passed;
    private int score;
    private String expression;
    private List<EvaluationResult> childResults;
    private String errorMessage;

    public static EvaluationResult failed(Long conditionId, String errorMessage) {
        return EvaluationResult.builder()
                .conditionId(conditionId)
                .passed(false)
                .score(0)
                .errorMessage(errorMessage)
                .build();
    }
}
