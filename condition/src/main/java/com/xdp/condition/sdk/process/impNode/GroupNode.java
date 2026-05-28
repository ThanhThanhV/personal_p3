package com.xdp.condition.sdk.process.impNode;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.RuleNode;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Deprecated
@Slf4j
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
            return EvaluationResult.failed(group, true, null, "Group has no children");
        }
        List<EvaluationResult> childResults = new ArrayList<>();
        // Evaluate all children
        for (RuleNode child : children) {
            EvaluationResult result = child.evaluate(context);
            childResults.add(result);
        }

        // Check if any child is INVALID → entire group is INVALID
        boolean anyInvalid = childResults.stream().anyMatch(EvaluationResult::isInvalid);
        if (anyInvalid) {
            return EvaluationResult.failed(group, anyInvalid, childResults, "One or more children have invalid expressions");
        }

        // Calculate group result based on operator (AND/OR)
        boolean groupResult;
        if ("AND".equalsIgnoreCase(group.getOperator())) {
            groupResult = evaluateAnd(childResults);
        } else if ("OR".equalsIgnoreCase(group.getOperator())) {
            groupResult = evaluateOr(childResults);
        } else {
            return EvaluationResult.failed(group, true, childResults, "Unknown operator: " + group.getExpression());
        }
        return EvaluationResult.ofGroup(group, groupResult, childResults);
    }

    private boolean evaluateAnd(List<EvaluationResult> results) {
        // AND: Tất cả phải pass HOẶC skipped
        // Nếu có 1 cái failed (và không phải skipped) → AND = false
        return results.stream().allMatch(r -> r.isPassed() || r.isSkipped());
    }

    private boolean evaluateOr(List<EvaluationResult> results) {
        // OR: Ít nhất 1 cái pass
        // Skipped không tính là pass
        return results.stream().anyMatch(r -> r.isPassed() && !r.isSkipped());
    }
}
