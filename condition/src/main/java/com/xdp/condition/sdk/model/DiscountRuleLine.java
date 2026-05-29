package com.xdp.condition.sdk.model;

import com.xdp.lib.dto.RequestContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Entity
@Table(
        name = "discount_rule_line",
        indexes = {
                @Index(
                        name = "discount_rule_line_idx_rule",
                        columnList = "companyId, discountRuleId, status"
                ),
                @Index(
                        name = "discount_rule_line_idx_item",
                        columnList = "companyId, itemId, itemCode, status"
                ),
                @Index(
                        name = "discount_rule_line_idx_group",
                        columnList = "companyId, itemGroupCode, status"
                ),
                @Index(
                        name = "discount_rule_line_idx_apply",
                        columnList = "companyId, applyType, status"
                ),
                @Index(
                        name = "discount_rule_line_idx_priority",
                        columnList = "companyId, discountRuleId, priority"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleLine extends BaseRuleLine {

    @Column(nullable = false)
    Long discountRuleId;

    /**
     * PERCENT / AMOUNT / FIX_PRICE
     */
    @Column(length = 50)
    String discountType;

    BigDecimal discountValue;

    public static DiscountRuleLine ofCreate(RequestContext context, DiscountRuleLine request) {
        DiscountRuleLine entity = DiscountRuleLine.builder()
                .discountRuleId(request.getDiscountRuleId())
                .applyType(request.getApplyType())
                .itemGroupCode(request.getItemGroupCode())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .priority(request.getPriority() == null ? 0 : request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        return entity;
    }

    public void ofUpdate(RequestContext context, DiscountRuleLine request) {
        applyUpdate(context, request);

        this.discountType = request.getDiscountType();
        this.discountValue = request.getDiscountValue();
        this.priority = request.getPriority() == null ? 0 : request.getPriority();
    }

}