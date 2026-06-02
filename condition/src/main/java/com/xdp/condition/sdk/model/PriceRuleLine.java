package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.TextUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.util.List;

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
                        name = "price_rule_line_idx_item_group",
                        columnList = "companyId, itemGroupCode, status"
                ),
                /*@Index(
                        name = "price_rule_line_idx_item_price",
                        columnList = "companyId, itemPriceId, status"
                ),*/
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
    Long priceRuleId;

    /**
     * PRICE_LIST / FIX_PRICE / FIX_PRICE_VALUE / PERCENT / AMOUNT
     */
    @Column(length = 50)
    String priceType;

    BigDecimal priceValue;

    public static PriceRuleLine ofCreate(
            RequestContext context,
            PriceRuleLine request
    ) {
        PriceRuleLine entity = PriceRuleLine.builder()
                .priceRuleId(request.getPriceRuleId())
                .applyType(request.getApplyType())
                .itemId(request.getItemId())
                .itemCode(request.getItemCode())
                .itemGroupCode(request.getItemGroupCode())
                //.itemPriceId(request.getItemPriceId())
                .transactionConditionType(request.getTransactionConditionType())
                .priceType(request.getPriceType())
                .priceValue(request.getPriceValue())
                .priority(request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        entity.normalizePrice();

        return entity;
    }

    public void ofUpdate(
            RequestContext context,
            PriceRuleLine request
    ) {
        applyUpdate(context, request);

        this.priceType = request.getPriceType();
        this.priceValue = request.getPriceValue();

        normalizePrice();
    }

    private void normalizePrice() {
        this.priceType = TextUtils.upper(this.priceType);

        if (ObjectUtils.isEmpty(this.priceType)) {
            this.priceType = ConditionConstants.PRICE_LIST;
        }

        if (!List.of(
                ConditionConstants.PRICE_LIST,
                ConditionConstants.FIX_PRICE,
                ConditionConstants.FIX_PRICE_VALUE,
                ConditionConstants.PERCENT,
                ConditionConstants.AMOUNT
        ).contains(this.priceType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_line_invalid_price_type);
        }

        if (!ConditionConstants.PRICE_LIST.equals(this.priceType)
                && this.priceValue == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_line_not_blank_price_value);
        }

        if (this.priceValue != null
                && this.priceValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_line_invalid_price_value_must_gte_zero);
        }

        if (ConditionConstants.PERCENT.equals(this.priceType)
                && this.priceValue.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_line_invalid_price_percent_must_lte_100);
        }
    }

}