package com.xdp.condition.sdk.model;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.md.sdk.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "business_rule_condition_index",
        indexes = {
                @Index(name = "business_rule_condition_i_idx_delete", columnList = "companyId, refType, refId"),
                @Index(name = "business_rule_condition_i_idx_brci_ref", columnList = "companyId, refType, refId, status"),
                @Index(name = "business_rule_condition_i_idx_brci_text", columnList = "companyId, refType, fieldKey, valueText"),
                @Index(name = "business_rule_condition_i_idx_brci_number", columnList = "companyId, refType, fieldKey, valueNumber"),
                @Index(name = "business_rule_condition_i_idx_brci_date", columnList = "companyId, refType, fieldKey, valueDate"),
                @Index(name = "business_rule_condition_i_idx_brci_boolean", columnList = "companyId, refType, fieldKey, valueBoolean")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BusinessRuleConditionIndex extends BaseEntity<Long> {

    @Id
    Long id;

    Long companyId;

    /**
     * PRICE_RULE / DISCOUNT_RULE
     */
    @Column(nullable = false, length = 50)
    String refType;

    /**
     * price_rule.id / discount_rule.id
     */
    @Column(nullable = false)
    Long refId;

    /**
     * business_rule_condition.id
     */
    Long conditionId;

    String sourceApplication;
    String sourceType;
    String sourceCode;
    String fieldKey;
    String valueKey;

    /**
     * == / IN / > / >= / < / <= / between
     */
    String operator;

    /**
     * string / number / date / boolean
     */
    String valueType;

    @Column(columnDefinition = "text")
    String valueText;

    BigDecimal valueNumber;

    Boolean valueBoolean;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant valueDate;

    @Column(columnDefinition = "text")
    String valueFrom;

    @Column(columnDefinition = "text")
    String valueTo;

    Boolean includeChildren;

    Boolean isMultiple;

    Integer score;

    Boolean required;

    Integer depth;

    Integer status;

    public static BusinessRuleConditionIndex of(
            RequestContext context,
            BusinessRuleCondition condition
    ) {
        return BusinessRuleConditionIndex.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .refType(condition.getRefType())
                .refId(condition.getRefId())
                .conditionId(condition.getId())
                .sourceApplication(condition.getSourceApplication())
                .sourceType(condition.getSourceType())
                .sourceCode(condition.getSourceCode())
                .fieldKey(condition.getFieldKey())
                .valueKey(condition.getValueKey())
                .operator(condition.getOperator())
                .valueType(condition.getValueType())
                .includeChildren(condition.isIncludeChildren())
                .isMultiple(condition.isMultiple())
                .score(condition.getScore())
                .required(condition.getRequired())
                .depth(condition.getDepth())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }
}