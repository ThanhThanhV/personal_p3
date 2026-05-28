package com.xdp.condition.sdk.utils;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Component
public class RuleApplyHelper {

    public int applyTypePriority(String applyType) {
        if ("ITEM".equals(applyType)) return 3;
        if ("ITEM_GROUP".equals(applyType)) return 2;
        if ("ALL".equals(applyType)) return 1;
        return 0;
    }

    public boolean matchTarget(
            String applyType,
            String itemGroup,
            Long itemPriceId,
            RuleApplyItemRequest item
    ) {
        if ("ITEM".equals(applyType)) {
            return Objects.equals(itemPriceId, item.getItemPriceId());
        }

        if ("ITEM_GROUP".equals(applyType)) {
            return Objects.equals(itemGroup, item.getItemGroup());
        }

        return "ALL".equals(applyType);
    }

    public BigDecimal quantity(RuleApplyItemRequest item) {
        return item.getQuantity() == null ? BigDecimal.ONE : item.getQuantity();
    }

    public BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal percent(BigDecimal base, BigDecimal rate) {
        if (base == null || rate == null) {
            return BigDecimal.ZERO;
        }

        return base.multiply(rate)
                .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
    }
    
}