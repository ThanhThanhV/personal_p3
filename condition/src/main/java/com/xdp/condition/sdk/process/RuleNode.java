package com.xdp.condition.sdk.process;

import com.xdp.condition.sdk.dto.EvaluationContext;
import com.xdp.condition.sdk.dto.EvaluationResult;

@Deprecated
public interface RuleNode {
    EvaluationResult evaluate(EvaluationContext context);
}
