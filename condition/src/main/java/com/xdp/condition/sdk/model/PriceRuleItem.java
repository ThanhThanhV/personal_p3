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
        name = "price_rule_item",
        indexes = {
                @Index(name = "price_rule_item_idx_rule", columnList = "companyId, priceRuleId, status"),
                @Index(name = "price_rule_item_idx_target", columnList = "companyId, applyType, itemGroup, itemPriceId")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PriceRuleItem extends BaseRuleItem {

    @Column(nullable = false)
    private Long priceRuleId;

    /**
     * FIX_PRICE / PRICE_LIST / FORMULA
     */
    @Column(length = 50)
    private String priceType;

    private BigDecimal priceValue;

    public static PriceRuleItem ofCreate(RequestContext context, PriceRuleItem request) {
        PriceRuleItem entity = PriceRuleItem.builder()
                .priceRuleId(request.getPriceRuleId())
                .applyType(request.getApplyType())
                .itemGroup(request.getItemGroup())
                .itemPriceId(request.getItemPriceId())
                .priceType(request.getPriceType())
                .priceValue(request.getPriceValue())
                .priority(request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        return entity;
    }

    public void ofUpdate(RequestContext context, PriceRuleItem request) {
        applyUpdate(context, request);

        this.priceType = request.getPriceType();
        this.priceValue = request.getPriceValue();
    }
}