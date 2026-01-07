package com.xdp.condition.sdk.process.impNode;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.RuleNode;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.Collections;

public class ConditionNode implements RuleNode {

    private final RuleConditionDTO condition;
    private final SpelExpressionParser parser = new SpelExpressionParser();

    public ConditionNode(RuleConditionDTO condition) {
        this.condition = condition;
    }

    @Override
    public EvaluationResult evaluate(EvaluationContext context) {
        try {
            // Prepare SpEL variables
            StandardEvaluationContext spelContext = prepareSpelContext(context);

            // Evaluate expression
            Expression expression = parser.parseExpression(condition.getExpression());
            Boolean result = expression.getValue(spelContext, Boolean.class);

            return EvaluationResult.builder()
                    .conditionId(condition.getId())
                    .passed(result != null && result)
                    .score(result != null && result ? condition.getScore() : 0)
                    .expression(condition.getExpression())
                    .build();
        } catch (Exception e) {
            return EvaluationResult.failed(condition.getId(), e.getMessage());
        }
    }

    private StandardEvaluationContext prepareSpelContext(EvaluationContext context) {
        StandardEvaluationContext spelContext = new StandardEvaluationContext();

        // Set giá trị từ input (vế trái)
        String fieldKey = condition.getFieldKey();
        Object inputValue = context.getInputValue(fieldKey);
        spelContext.setVariable(fieldKey.replace("#", ""), inputValue);

        // Set giá trị từ RuleCondition (vế phải) - đã xử lý includeChildren
        String valueKey = condition.getValueKey();
        Object preparedValue = context.getPreparedValue(condition.getId());
        spelContext.setVariable(valueKey.replace("#", "").replace(".value", ""),
                Collections.singletonMap("value", preparedValue));

        return spelContext;
    }
}
