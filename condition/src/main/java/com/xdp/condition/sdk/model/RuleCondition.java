package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;

import java.util.Map;

@Deprecated
@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
@Table(indexes = {
        // Index cho DELETE query
        @Index(name = "idx_rc_delete", columnList = "companyId, promotionRuleId"),

        // Index cho SELECT subquery (driving query)
        @Index(name = "idx_rc_lookup", columnList = "companyId, fieldKey, promotionRuleId"),

        // Index cho SELECT main query
        @Index(name = "idx_rc_promotion", columnList = "promotionRuleId, id")
})
public class RuleCondition extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long parentId;
    private Long promotionRuleId;
    private Long companyId;
    private String itemType; // condition or group
    private String sourceApplication;
    private String sourceType;
    private String sourceCode;
    private String fieldKey;
    private String valueKey;
    private String operator;
    private String valueType;
    @Column(columnDefinition = "text")
    private String value; // array to String or String to String
    private boolean includeChildren;
    private boolean isMultiple;
    //    private String description;
    private Integer score;
    @Column(columnDefinition = "text")
    private String expression;
    @Builder.Default
    private Boolean required = true; // TRUE = LOẠI nếu thiếu, FALSE = skip nếu thiếu
    private Integer depth;


    public static RuleCondition of(Long companyId, Long promotionRuleId, Long parentId, Integer depth, Map<String, Object> condition) {
        String itemType = MapConditionUtils.getString(condition, "itemType", "group");
        Boolean isMultiple = MapConditionUtils.getBoolean(condition, "isMultiple", Boolean.FALSE);
        String valueType = MapConditionUtils.getString(condition, "valueType", "string");
        RuleConditionBuilder builder = RuleCondition
                .builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .parentId(parentId)
                .promotionRuleId(promotionRuleId)
                .itemType(itemType)
                .depth(depth)
                .expression(MapConditionUtils.getString(condition, "expression"))
                .sourceApplication(MapConditionUtils.getString(condition, "sourceApplication"))
                .sourceType(MapConditionUtils.getString(condition, "sourceType"))
                .sourceCode(MapConditionUtils.getString(condition, "sourceCode"))
                .fieldKey(MapConditionUtils.getString(condition, "fieldKey"))
                .valueKey("#".concat(MapConditionUtils.getString(condition, "id")))
                .valueType(valueType)
                .value(MapConditionUtils.toJsonValue(condition.get("value")))
                .includeChildren(MapConditionUtils.getBoolean(condition, "includeChildren", Boolean.FALSE))
                .isMultiple(isMultiple)
//                .description(MapConditionUtils.getString(condition,"description"))
                .score(MapConditionUtils.getInteger(condition, "score"))
                .required(MapConditionUtils.getBoolean(condition, "required", Boolean.TRUE));
        if (itemType.equals("group")) {
            builder.operator(MapConditionUtils.getString(condition, "logicalOperator"));
        } else {
            builder.operator(MapConditionUtils.getString(condition, "operator"));
        }
        return builder.build();
    }
}
