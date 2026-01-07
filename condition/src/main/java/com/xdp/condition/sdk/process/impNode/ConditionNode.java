package com.xdp.condition.sdk.process.impNode;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.RuleNode;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.Collection;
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
            // Validate có đủ dữ liệu không
            String validationError = validateData(context);
            if (validationError != null) {
                return EvaluationResult.builder()
                        .conditionId(condition.getId())
                        .passed(false)
                        .score(0)
                        .expression(condition.getExpression())
                        .errorMessage(validationError)
                        .build();
            }

            // Prepare SpEL variables
            StandardEvaluationContext spelContext = prepareSpelContext(context);

            // Translate expression to valid SpEL
            String translatedExpression = translateExpression(condition.getExpression());

            // Evaluate expression
            Expression expression = parser.parseExpression(translatedExpression);
            Boolean result = expression.getValue(spelContext, Boolean.class);

            return EvaluationResult.builder()
                    .conditionId(condition.getId())
                    .passed(result != null && result)
                    .score(result != null && result ? condition.getScore() : 0)
                    .expression(condition.getExpression())
                    .build();
        } catch (Exception e) {
            // Bất kỳ lỗi gì → trả về false
            return EvaluationResult.builder()
                    .conditionId(condition.getId())
                    .passed(false)
                    .score(0)
                    .expression(condition.getExpression())
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    /**
     * Validate dữ liệu trước khi evaluate
     * Nếu thiếu input → bỏ qua, đánh false luôn
     */
    private String validateData(EvaluationContext context) {
        // Check input value (vế trái) - nếu null thì bỏ qua
        String fieldKey = condition.getFieldKey();
        Object inputValue = context.getInputValue(fieldKey);
        if (inputValue == null) {
            return "Skip: No input value for field: " + fieldKey;
        }

        // Check prepared value (vế phải) - nếu null thì bỏ qua
        Object preparedValue = context.getPreparedValue(condition.getId());
        if (preparedValue == null) {
            return "Skip: No prepared value for condition: " + condition.getId();
        }

        return null; // Valid - có đủ dữ liệu
    }

    /**
     * Translate custom syntax to valid SpEL
     * Example: "#saleOrgs in #kp68eijz" -> "#kp68eijz.contains(#saleOrgs)"
     */
    private String translateExpression(String expression) {
        if (expression == null) return "";

        // Pattern: "A in B" -> "B.contains(A)"
        String result = expression.replaceAll(
                "(#\\w+)\\s+(?i)in\\s+(#\\w+)",
                "$2.contains($1)"
        );

        // Pattern: "A not in B" -> "!B.contains(A)"
        result = result.replaceAll(
                "(#\\w+)\\s+(?i)not\\s+in\\s+(#\\w+)",
                "!$2.contains($1)"
        );

        return result;
    }

    private StandardEvaluationContext prepareSpelContext(EvaluationContext context) {
        StandardEvaluationContext spelContext = new StandardEvaluationContext();

        // Set giá trị từ input (vế trái)
        String fieldKey = condition.getFieldKey();
        Object inputValue = context.getInputValue(fieldKey);
        spelContext.setVariable(fieldKey.replace("#",""), inputValue);

        // Set giá trị từ RuleCondition (vế phải) - đã xử lý includeChildren
        String valueKey = condition.getValueKey();
        Object preparedValue = context.getPreparedValue(condition.getId());

        spelContext.setVariable(valueKey.replace("#",""), preparedValue);

        return spelContext;
    }

    // Helper class để wrap value
    public static class ValueWrapper {
        private final Object value;

        public ValueWrapper(Object value) {
            this.value = value;
        }

        public Object getValue() {
            return value;
        }

        // Support contains() cho List/Collection
        public boolean contains(Object item) {
            if (value instanceof Collection) {
                return ((Collection<?>) value).contains(item);
            }
            if (value != null && value.equals(item)) {
                return true;
            }
            return false;
        }
    }

    public int getScore() {
        return condition.getScore() != null ? condition.getScore() : 0;
    }
}
