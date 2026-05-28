package com.xdp.condition.sdk.handler.rule;

import com.fasterxml.jackson.databind.JsonNode;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;

public interface RuleEngineHandler {

    ConditionConstants.RuleEngineType getType();

    Object match(RequestContext context, JsonNode payload);

    Object applyItems(RequestContext context, JsonNode payload);

}