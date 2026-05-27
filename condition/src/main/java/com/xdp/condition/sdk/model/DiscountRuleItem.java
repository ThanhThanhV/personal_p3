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
        name = "discount_rule_item",
        indexes = {
                @Index(name = "discount_rule_item_idx_rule", columnList = "companyId, discountRuleId, status"),
                @Index(name = "discount_rule_item_idx_target", columnList = "companyId, applyType, itemGroup, itemPriceId")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleItem extends BaseRuleItem {

    @Column(nullable = false)
    Long discountRuleId;

    /**
     * PERCENT / AMOUNT / FIX_PRICE
     */
    @Column(length = 50)
    String discountType;

    BigDecimal discountValue;

    public static DiscountRuleItem ofCreate(RequestContext context, DiscountRuleItem request) {
        DiscountRuleItem entity = DiscountRuleItem.builder()
                .discountRuleId(request.getDiscountRuleId())
                .applyType(request.getApplyType())
                .itemGroup(request.getItemGroup())
                .itemPriceId(request.getItemPriceId())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .priority(request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        return entity;
    }

    public void ofUpdate(RequestContext context, DiscountRuleItem request) {
        applyUpdate(context, request);

        this.discountType = request.getDiscountType();
        this.discountValue = request.getDiscountValue();
    }

}