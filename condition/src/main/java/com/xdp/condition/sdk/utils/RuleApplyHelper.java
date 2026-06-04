package com.xdp.condition.sdk.utils;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Component
public class RuleApplyHelper {

    public int applyTypePriority(String applyType) {
        if (ConditionConstants.APPLY_TYPE_ITEM.equals(applyType)) return 3;
        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(applyType)) return 2;
        if (ConditionConstants.APPLY_TYPE_ALL.equals(applyType)) return 1;
        return 0;
    }

    public boolean matchTarget(
            String applyType,
            Long lineItemPriceId,
            Long lineItemId,
            String lineItemCode,
            String lineItemGroupCode,
            RuleApplyItemRequest itemRequest
    ) {
        if (ConditionConstants.APPLY_TYPE_ITEM.equals(applyType)) {
            if (lineItemPriceId != null && itemRequest.getItemPriceId() != null) {
                return Objects.equals(lineItemPriceId, itemRequest.getItemPriceId());
            }

            return Objects.equals(lineItemId, itemRequest.getItemId())
                    || TextUtils.equalsIgnoreCase(lineItemCode, itemRequest.getItemCode());
        }

        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(applyType)) {
            return TextUtils.equalsIgnoreCase(lineItemGroupCode, itemRequest.getItemGroupCode());
        }

        return ConditionConstants.APPLY_TYPE_ALL.equals(applyType);
    }

    public BigDecimal quantity(RuleApplyItemRequest item) {
        return item.getQuantity() == null ? BigDecimal.ONE : item.getQuantity();
    }

    public BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal percent(BigDecimal base, BigDecimal rate) {
        if (base == null || rate == null) return BigDecimal.ZERO;

        return base.multiply(rate)
                .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
    }

}