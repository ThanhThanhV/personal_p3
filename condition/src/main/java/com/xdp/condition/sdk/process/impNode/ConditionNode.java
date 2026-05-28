package com.xdp.condition.sdk.process.impNode;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.RuleNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.Collection;

@Deprecated
@Slf4j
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
            EvaluationResult validationError = validateData(context);
            if (validationError != null) {
                return validationError;
            }

            // Prepare SpEL variables
            StandardEvaluationContext spelContext = prepareSpelContext(context);

            // Translate expression to valid SpEL
            String translatedExpression = translateExpression(condition.getExpression());

            // Evaluate expression
            Expression expression = parser.parseExpression(translatedExpression);
            Boolean result = expression.getValue(spelContext, Boolean.class);

            return EvaluationResult.ofCondition(condition, result);
        } catch (Exception e) {
            // Bất kỳ lỗi gì → trả về false
//            return EvaluationResult.builder()
//                    .ruleConditionId(ruleCondition.getId())
//                    .passed(false)
//                    .score(0)
//                    .expression(ruleCondition.getExpression())
//                    .errorMessage(e.getMessage())
//                    .build();
            return EvaluationResult.failed(condition, true, e.getMessage());
        }
    }

    private EvaluationResult validateData(EvaluationContext context) {
        // Check input value (vế trái) - nếu null thì bỏ qua
        String fieldKey = condition.getFieldKey();
        Object inputValue = context.getInputValue(fieldKey);
        if (inputValue == null) {
            return EvaluationResult.skip(condition, "Skip: No input value for field: " + fieldKey);
        }
        // Check prepared value (vế phải) - nếu null thì bỏ qua
        Object preparedValue = context.getPreparedValue(condition.getId());
        if (preparedValue == null) {
            return EvaluationResult.skip(condition, "Skip: No prepared value for condition: " + condition.getId());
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
        spelContext.setVariable(fieldKey.replace("#", ""), inputValue);

        // Set giá trị từ RuleCondition (vế phải) - đã xử lý includeChildren
        String valueKey = condition.getValueKey();
        Object preparedValue = context.getPreparedValue(condition.getId());

        // FIX: Đưa preparedValue trực tiếp vào variable, không wrap trong Map
        String valueVarName = valueKey.replace("#", "");
        spelContext.setVariable(valueVarName, preparedValue);
        return spelContext;
    }

//    // Helper class để wrap value
//    public static class ValueWrapper {
//        private final Object value;
//
//        public ValueWrapper(Object value) {
//            this.value = value;
//        }
//
//        public Object getValue() {
//            return value;
//        }
//
//        // Support contains() cho List/Collection
//        public boolean contains(Object item) {
//            if (value instanceof Collection) {
//                return ((Collection<?>) value).contains(item);
//            }
//            if (value != null && value.equals(item)) {
//                return true;
//            }
//            return false;
//        }
//    }
}
