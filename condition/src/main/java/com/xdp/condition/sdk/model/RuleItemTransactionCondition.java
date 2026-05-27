package com.xdp.condition.sdk.model;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.md.sdk.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(
        name = "rule_item_transaction_condition",
        indexes = {
                @Index(name = "rule_item_trans_condition_idx_ref", columnList = "companyId, refType, refId, status"),
                @Index(name = "rule_item_trans_condition_idx_range", columnList = "companyId, refType, refId, conditionType, fromValue, toValue")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleItemTransactionCondition extends PersistableEntity<Long> {

    @Id
    Long id;

    /**
     * PRICE_RULE_ITEM / DISCOUNT_RULE_ITEM
     */
    @Column(nullable = false, length = 50)
    String refType;

    /**
     * price_rule_item.id hoặc discount_rule_item.id
     */
    @Column(nullable = false)
    Long refId;

    /**
     * amount / quantity
     */
    @Column(nullable = false, length = 50)
    String conditionType;

    BigDecimal fromValue;

    BigDecimal toValue;

    /**
     * Giá trị áp dụng khi match khoảng này.
     * Ví dụ:
     * quantity 1-5 giảm 3%
     * quantity 6-10 giảm 5%
     */
    BigDecimal actionValue;

    /**
     * PERCENT / AMOUNT / FIX_PRICE / FIX_PRICE_VALUE
     * Có thể null nếu lấy theo rule item cha.
     */
    String actionType;

    Integer priority;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> configs;

    public static RuleItemTransactionCondition ofCreate(
            RequestContext context,
            RuleItemTransactionCondition request
    ) {
        Instant now = context.getRequestTime();

        return RuleItemTransactionCondition.builder()
                .id(SnowflakeId.getInstance().nextId())
                .refType(request.getRefType())
                .refId(request.getRefId())
                .conditionType(request.getConditionType())
                .fromValue(request.getFromValue())
                .toValue(request.getToValue())
                .actionType(request.getActionType())
                .actionValue(request.getActionValue())
                .priority(request.getPriority() == null ? 0 : request.getPriority())
                .configs(request.getConfigs())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .createDate(now)
                .modifiedDate(now)
                .build();
    }

    public void ofUpdate(
            RequestContext context,
            RuleItemTransactionCondition request
    ) {
        this.conditionType = request.getConditionType();
        this.fromValue = request.getFromValue();
        this.toValue = request.getToValue();
        this.actionType = request.getActionType();
        this.actionValue = request.getActionValue();
        this.priority = request.getPriority() == null ? 0 : request.getPriority();
        this.configs = request.getConfigs();
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }

}