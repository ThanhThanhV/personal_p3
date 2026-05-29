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
        name = "price_rule_line",
        indexes = {
                @Index(
                        name = "price_rule_line_idx_rule",
                        columnList = "companyId, priceRuleId, status"
                ),
                @Index(
                        name = "price_rule_line_idx_item",
                        columnList = "companyId, itemId, itemCode, status"
                ),
                @Index(
                        name = "price_rule_line_idx_item_price",
                        columnList = "companyId, itemPriceId, status"
                ),
                @Index(
                        name = "price_rule_line_idx_apply",
                        columnList = "companyId, applyType, status"
                ),
                @Index(
                        name = "price_rule_line_idx_priority",
                        columnList = "companyId, priceRuleId, priority"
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
public class PriceRuleLine extends BaseRuleLine {

    @Column(nullable = false)
    private Long priceRuleId;

    /**
     * FIX_PRICE / PRICE_LIST / FORMULA
     */
    @Column(length = 50)
    private String priceType;

    private BigDecimal priceValue;

    public static PriceRuleLine ofCreate(RequestContext context, PriceRuleLine request) {
        PriceRuleLine entity = PriceRuleLine.builder()
                .priceRuleId(request.getPriceRuleId())
                .applyType(request.getApplyType())
                .itemGroupCode(request.getItemGroupCode())
                .priceType(request.getPriceType())
                .priceValue(request.getPriceValue())
                .priority(request.getPriority() == null ? 0 : request.getPriority())
                .priority(request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        return entity;
    }

    public void ofUpdate(RequestContext context, PriceRuleLine request) {
        applyUpdate(context, request);

        this.priceType = request.getPriceType();
        this.priceValue = request.getPriceValue();
        this.priority = request.getPriority() == null ? 0 : request.getPriority();
    }

}