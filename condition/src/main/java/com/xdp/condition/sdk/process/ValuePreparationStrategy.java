package com.xdp.condition.sdk.process;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.RuleConditionDTO;

import java.util.List;
import java.util.Map;

@Deprecated
public interface ValuePreparationStrategy {
    Object prepareValue(RuleConditionDTO condition, Map<String, List<ConditionDTO>> mapCondition);

    List<String> prepareReferValue(RuleConditionDTO condition, Map<String, List<ConditionDTO>> mapCondition);
}
