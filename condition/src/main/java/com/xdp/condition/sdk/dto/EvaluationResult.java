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

    // Flags để phân biệt các trạng thái
    @Builder.Default
    private boolean skipped = false;     // Condition bị skip vì thiếu data (score = 0, nhưng OK)
    @Builder.Default
    private boolean invalid = false;        // Expression sai hoặc lỗi nghiêm trọng (LOẠI promotion)
    private String skipReason;      // Lý do skip (VD: "Missing input for #saleOrgs")
    private String errorMessage;    // Lỗi chi tiết (nếu invalid = true)

    public static EvaluationResult failed(RuleConditionDTO ruleCondition, boolean invalid, String errorMessage) {
        return failed(ruleCondition, invalid, null, errorMessage);
    }

    public static EvaluationResult failed(RuleConditionDTO ruleCondition, boolean invalid, List<EvaluationResult> childResults, String errorMessage) {
        return EvaluationResult.builder()
                .ruleConditionId(ruleCondition.getId())
                .passed(false)
                .score(0)
                .invalid(invalid)
                .expression(ruleCondition.getExpression())
                .childResults(childResults)
                .errorMessage(errorMessage)
                .build();
    }

    public static EvaluationResult skip(RuleConditionDTO ruleCondition, String skipReason) {
        return EvaluationResult.builder()
                .ruleConditionId(ruleCondition.getId())
                .passed(true)
                .skipped(true)
                .invalid(ruleCondition.getRequired())
                .score(0)
                .expression(ruleCondition.getExpression())
                .skipReason(skipReason)
                .build();
    }

    public static EvaluationResult ofGroup(RuleConditionDTO group, boolean groupResult, List<EvaluationResult> childResults) {
        int score = 0;
        if (groupResult) {
            if (group.getScore() != null && group.getScore() > 0) {
                score = group.getScore();
            } else {
                score = childResults.stream().mapToInt(EvaluationResult::getScore).sum();
            }
        }
        return EvaluationResult.builder()
                .ruleConditionId(group.getId())
                .passed(groupResult)
                .score(score)
                .expression(group.getExpression())
                .build();
    }

    public static EvaluationResult ofCondition(RuleConditionDTO condition, Boolean conditionResult) {
        Boolean invalid = false;
        Boolean passed = false;
        int score = 0;
        if (conditionResult != null && conditionResult) {
            passed = true;
            score = condition.getScore() != null ? condition.getScore() : 0;
        } else if (condition.getRequired()) {
            invalid = true;
        }
        return EvaluationResult.builder()
                .ruleConditionId(condition.getId())
                .passed(passed)
                .score(score)
                .expression(condition.getExpression())
                .invalid(invalid)
                .build();
    }
}
