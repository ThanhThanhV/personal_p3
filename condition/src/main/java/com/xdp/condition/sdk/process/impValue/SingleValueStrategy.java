package com.xdp.condition.sdk.process.impValue;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.ValuePreparationStrategy;

import java.util.*;

public class SingleValueStrategy implements ValuePreparationStrategy {
    @Override
    public Object prepareValue(RuleConditionDTO condition, Map<String, List<ConditionDTO>> mapCondition) {
        Object rawValue = condition.getValue();

        if (!condition.isIncludeChildren()) {
            return convertByType(rawValue, condition.getValueType());
        }

        // Include children: expand value
        return expandWithChildren(rawValue, condition.getFieldKey(), mapCondition, condition.getValueType());
    }

    public Object convertByType(Object value, String valueType) {
        if (value == null) return null;

        switch (valueType.toLowerCase()) {
            case "number":
                return value instanceof Number ? value : Double.parseDouble(value.toString());
            case "date":
                // Handle date conversion
                return value; // Simplified
            case "string":
            default:
                return value.toString();
        }
    }

    public Object expandWithChildren(Object value, String fieldKey,
                                      Map<String, List<ConditionDTO>> mapCondition,
                                      String valueType) {
        List<ConditionDTO> conditions = mapCondition.get(fieldKey);
        if (conditions == null || conditions.isEmpty()) {
            return convertByType(value, valueType);
        }

        // Tìm node có code = value
        String valueStr = value.toString();
        ConditionDTO parent = conditions.stream()
                .filter(c -> valueStr.equals(c.getCode()))
                .findFirst()
                .orElse(null);

        if (parent == null) {
            return convertByType(value, valueType);
        }

        // Lấy tất cả children
        Set<Object> expandedValues = new HashSet<>();
        expandedValues.add(convertByType(valueStr, valueType));
        collectChildren(parent.getId(), conditions, expandedValues, valueType);

        return expandedValues.size() == 1 ? expandedValues.iterator().next() : new ArrayList<>(expandedValues);
    }

    private void collectChildren(Long parentId, List<ConditionDTO> conditions,
                                 Set<Object> result, String valueType) {
        conditions.stream()
                .filter(c -> parentId.equals(c.getParentId()))
                .forEach(child -> {
                    result.add(convertByType(child.getCode(), valueType));
                    collectChildren(child.getId(), conditions, result, valueType);
                });
    }
}
