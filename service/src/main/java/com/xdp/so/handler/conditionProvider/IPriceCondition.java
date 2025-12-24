package com.xdp.so.handler.conditionProvider;


import com.xdp.lib.dto.RequestContext;
import com.xdp.so.model.condition.PromotionRule;

public interface IPriceCondition {
    String getConditionType();

    PromotionRule createPriceCondition(RequestContext context, PromotionRule condition);
}
