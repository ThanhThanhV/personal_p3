package com.xdp.condition.sdk.handler.rule;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.exceptions.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleEngineHandlerFactory {

    final List<RuleEngineHandler> handlers;

    Map<ConditionConstants.RuleEngineType, RuleEngineHandler> handlerMap;

    @PostConstruct
    public void init() {
        handlerMap = handlers.stream()
                .collect(Collectors.toMap(
                        RuleEngineHandler::getType,
                        Function.identity()
                ));
    }

    public RuleEngineHandler getHandler(ConditionConstants.RuleEngineType type) {
        RuleEngineHandler handler = handlerMap.get(type);
        if (handler == null) {
            throw new BusinessException("unsupported_rule_engine_type");
        }

        return handler;
    }

}