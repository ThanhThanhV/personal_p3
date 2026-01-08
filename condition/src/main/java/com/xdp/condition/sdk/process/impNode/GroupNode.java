package com.xdp.condition.sdk.process.impNode;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.RuleNode;

import java.util.ArrayList;
import java.util.List;

public class GroupNode implements RuleNode {
    private final RuleConditionDTO group;
    private final List<RuleNode> children = new ArrayList<>();

    public GroupNode(RuleConditionDTO group) {
        this.group = group;
    }

    public void addChild(RuleNode child) {
        children.add(child);
    }

    @Override
    public EvaluationResult evaluate(EvaluationContext context) {
        if (children.isEmpty()) {
            return EvaluationResult.failed(group.getId(), "Group has no children");
        }

        List<EvaluationResult> childResults = new ArrayList<>();
        boolean groupResult;

        if ("AND".equalsIgnoreCase(group.getExpression())) {
            groupResult = evaluateAnd(context, childResults);
        } else if ("OR".equalsIgnoreCase(group.getExpression())) {
            groupResult = evaluateOr(context, childResults);
        } else {
            return EvaluationResult.failed(group.getId(), "Unknown operator: " + group.getExpression());
        }

        int totalScore = calculateScore(childResults, groupResult);

        return EvaluationResult.builder()
                .ruleConditionId(group.getId())
                .passed(groupResult)
                .score(totalScore)
                .expression(group.getExpression())
                .childResults(childResults)
                .build();
    }

    private boolean evaluateAnd(EvaluationContext context, List<EvaluationResult> results) {
        boolean allPassed = true;
        for (RuleNode child : children) {
            EvaluationResult result = child.evaluate(context);
            results.add(result);
            if (!result.isPassed()) {
                allPassed = false;
            }
        }
        return allPassed;
    }

    private boolean evaluateOr(EvaluationContext context, List<EvaluationResult> results) {
        boolean anyPassed = false;
        for (RuleNode child : children) {
            EvaluationResult result = child.evaluate(context);
            results.add(result);
            if (result.isPassed()) {
                anyPassed = true;
            }
        }
        return anyPassed;
    }

    private int calculateScore(List<EvaluationResult> childResults, boolean groupPassed) {
        // Nếu có score ở root (depth=0)
        if (group.getScore() != null && group.getScore() > 0) {
            return groupPassed ? group.getScore() : 0;
        }

        // Mở rộng: tính tổng score của children (cho tương lai)
        return childResults.stream()
                .filter(EvaluationResult::isPassed)
                .mapToInt(EvaluationResult::getScore)
                .sum();
    }
}
