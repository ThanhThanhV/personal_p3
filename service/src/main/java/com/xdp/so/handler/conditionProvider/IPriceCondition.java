package com.xdp.so.handler.conditionProvider;


import com.xdp.lib.dto.RequestContext;
import com.xdp.so.model.condition.PriceCondition;

public interface IPriceCondition {
    String getConditionType();

    PriceCondition createPriceCondition(RequestContext context, PriceCondition condition);
}
