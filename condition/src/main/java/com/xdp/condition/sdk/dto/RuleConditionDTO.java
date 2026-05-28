package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.utils.MapConditionUtils;
import lombok.*;

import java.util.List;

@Deprecated
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleConditionDTO {
    private Long id;
    private Long parentId;
    private Long promotionRuleId;
    private String itemType; // condition or group
    private String sourceApplication;
    private String sourceType;
    private String sourceCode;
    private String fieldKey;
    private String operator;
    private String valueKey;
    private String valueType;
    private Object value;
    private List<Object> listValue;
    private boolean includeChildren;
    private boolean isMultiple;
    private Integer score;
    private String expression;
    private Integer depth;
    @Builder.Default
    private Boolean required = true; // TRUE = LOẠI nếu thiếu, FALSE = skip nếu thiếu
    private String referKey;
    private Object referValue;
    private List<Object> referListValue;
    private boolean referIncludeChildren;
    private boolean referIsMultiple;


    public RuleConditionDTO(Long id, Long parentId, Long promotionRuleId, String itemType, String sourceApplication,
                            String sourceType, String sourceCode, String fieldKey, String operator, String valueKey, String valueType,
                            String value, boolean includeChildren, boolean isMultiple, Integer score, String expression, Integer depth, Boolean required) {
        this.id = id;
        this.parentId = parentId;
        this.promotionRuleId = promotionRuleId;
        this.itemType = itemType;
        this.sourceApplication = sourceApplication;
        this.sourceType = sourceType;
        this.sourceCode = sourceCode;
        this.fieldKey = fieldKey;
        this.operator = operator;
        this.valueKey = valueKey;
        this.valueType = valueType;
        this.includeChildren = includeChildren;
        this.isMultiple = isMultiple;
        this.score = score;
        this.expression = expression;
        this.depth = depth;
        if (isMultiple) {
            this.listValue = MapConditionUtils.parseJsonValue(value);
        } else {
            this.value = MapConditionUtils.parseJsonSingle(value);
        }
        this.required = required != null ? required : true;
    }
}
