package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.md.sdk.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.Map;

@Entity
@Table(
        name = "business_rule_condition",
        indexes = {
                @Index(name = "business_rule_condition_idx_delete", columnList = "companyId, refType, refId"),
                @Index(name = "business_rule_condition_idx_lookup", columnList = "companyId, refType, fieldKey, refId"),
                @Index(name = "business_rule_condition_idx_ref", columnList = "refType, refId, id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BusinessRuleCondition extends BaseEntity<Long> {

    @Id
    Long id;

    Long companyId;

    Long parentId;

    String refType; // PRICE_RULE / DISCOUNT_RULE
    Long refId;

    String itemType; // condition / group

    String sourceApplication;
    String sourceType;
    String sourceCode;
    String fieldKey;

    /**
     * Ví dụ: #p3m1g61n
     */
    String valueKey;

    /**
     * group thì operator = AND / OR
     * condition thì operator = == / IN / between...
     */
    String operator;

    String valueType;

    @Column(columnDefinition = "text")
    String value;

    boolean includeChildren;
    boolean isMultiple;

    Integer score;

    @Column(columnDefinition = "text")
    String expression;

    @Builder.Default
    Boolean required = true;

    Integer depth;

    Integer status;

    public static BusinessRuleCondition of(
            Long companyId,
            String refType,
            Long refId,
            Long parentId,
            Integer depth,
            Map<String, Object> condition
    ) {
        String itemType = MapConditionUtils.getString(condition, "itemType", "group").toLowerCase();
        Boolean isMultiple = MapConditionUtils.getBoolean(condition, "isMultiple", Boolean.FALSE);
        String valueType = MapConditionUtils.getString(condition, "valueType", "string");
        String id = MapConditionUtils.getString(condition, "id");

        BusinessRuleConditionBuilder builder = BusinessRuleCondition
                .builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .parentId(parentId)
                .refType(refType)
                .refId(refId)
                .itemType(itemType)
                .depth(depth)
                .expression(MapConditionUtils.getString(condition, "expression"))
                .sourceApplication(MapConditionUtils.getString(condition, "sourceApplication"))
                .sourceType(MapConditionUtils.getString(condition, "sourceType"))
                .sourceCode(MapConditionUtils.getString(condition, "sourceCode"))
                .fieldKey(MapConditionUtils.getString(condition, "fieldKey"))
                .valueKey(id != null ? "#" + id : "#")
                .valueType(valueType)
                .value(MapConditionUtils.toJsonValue(condition.get("value")))
                .includeChildren(MapConditionUtils.getBoolean(condition, "includeChildren", Boolean.FALSE))
                .isMultiple(isMultiple)
                .score(MapConditionUtils.getInteger(condition, "score"))
                .required(MapConditionUtils.getBoolean(condition, "required", Boolean.TRUE))
                .status(ApplicationConstants.ENTITY_ACTIVE);

        if ("group".equals(itemType)) {
            builder.operator(MapConditionUtils.getString(condition, "logicalOperator"));
        } else {
            builder.operator(MapConditionUtils.getString(condition, "operator"));
        }

        return builder.build();
    }

}