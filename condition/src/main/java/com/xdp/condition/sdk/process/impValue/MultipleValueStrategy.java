package com.xdp.condition.sdk.process.impValue;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.ValuePreparationStrategy;

import java.util.*;
import java.util.stream.Collectors;

@Deprecated
public class MultipleValueStrategy implements ValuePreparationStrategy {
    private final SingleValueStrategy singleStrategy = new SingleValueStrategy();

    @Override
    public Object prepareValue(RuleConditionDTO condition, Map<String, List<ConditionDTO>> mapCondition) {
        List<Object> values = condition.getListValue();
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }

        if (!condition.isIncludeChildren()) {
            return values.stream()
                    .map(v -> convertByType(v, condition.getValueType()))
                    .collect(Collectors.toList());
        }

        // Include children: expand each value
        Set<Object> expandedValues = new HashSet<>();
        for (Object value : values) {
            Object expanded = expandWithChildren(value, condition.getFieldKey(),
                    mapCondition, condition.getValueType());
            if (expanded instanceof Collection) {
                expandedValues.addAll((Collection<?>) expanded);
            } else {
                expandedValues.add(expanded);
            }
        }

        return new ArrayList<>(expandedValues);
    }

    @Override
    public List<String> prepareReferValue(RuleConditionDTO condition, Map<String, List<ConditionDTO>> mapCondition) {
        return List.of();
    }

    private Object convertByType(Object value, String valueType) {
        // Reuse logic from SingleValueStrategy
        return singleStrategy.convertByType(value, valueType);
    }

    private Object expandWithChildren(Object value, String fieldKey,
                                      Map<String, List<ConditionDTO>> mapCondition,
                                      String valueType) {
        return singleStrategy.expandWithChildren(value, fieldKey, mapCondition, valueType);
    }
}
