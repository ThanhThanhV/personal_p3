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
                        name = "discount_rule_line_idx_item_group",
                        columnList = "companyId, itemGroupCode, status"
                ),
                /*@Index(
                        name = "discount_rule_line_idx_item_price",
                        columnList = "companyId, itemPriceId, status"
                ),*/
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
     * PERCENT / AMOUNT / FIX_PRICE_VALUE
     */
    @Column(length = 50)
    String discountType;

    BigDecimal discountValue;

    public static DiscountRuleLine ofCreate(
            RequestContext context,
            DiscountRuleLine request
    ) {
        DiscountRuleLine entity = DiscountRuleLine.builder()
                .discountRuleId(request.getDiscountRuleId())
                .applyType(request.getApplyType())
                .itemId(request.getItemId())
                .itemCode(request.getItemCode())
                .itemGroupCode(request.getItemGroupCode())
                //.itemPriceId(request.getItemPriceId())
                .transactionConditionType(request.getTransactionConditionType())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .priority(request.getPriority())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        entity.normalizeDiscount();

        return entity;
    }

    public void ofUpdate(
            RequestContext context,
            DiscountRuleLine request
    ) {
        applyUpdate(context, request);

        this.discountType = request.getDiscountType();
        this.discountValue = request.getDiscountValue();

        normalizeDiscount();
    }

    private void normalizeDiscount() {
        this.discountType = TextUtils.upper(this.discountType);

        if (ObjectUtils.isEmpty(this.discountType)) {
            this.discountType = ConditionConstants.PERCENT;
        }

        if (!List.of(
                ConditionConstants.PERCENT,
                ConditionConstants.AMOUNT,
                ConditionConstants.FIX_PRICE_VALUE
        ).contains(this.discountType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_invalid_discount_type);
        }

        if (this.discountValue == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_not_blank_discount_value);
        }

        if (this.discountValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_invalid_discount_value_must_gte_zero);
        }

        if (ConditionConstants.PERCENT.equals(this.discountType)
                && this.discountValue.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_invalid_discount_percent_must_lte_100);
        }
    }

}