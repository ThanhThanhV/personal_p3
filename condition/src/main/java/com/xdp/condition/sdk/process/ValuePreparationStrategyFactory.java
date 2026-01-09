package com.xdp.condition.sdk.process;


import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.impValue.MultipleValueStrategy;
import com.xdp.condition.sdk.process.impValue.SingleValueStrategy;

public class ValuePreparationStrategyFactory {
    public static ValuePreparationStrategy getStrategy(RuleConditionDTO condition) {
        return condition.isMultiple() ? new MultipleValueStrategy() : new SingleValueStrategy();
    }
}
