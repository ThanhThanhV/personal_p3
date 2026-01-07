package com.xdp.condition.sdk.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Data
public class EvaluationContext {
    private final Map<String, Object> inputValues;
    private final Map<Long, Object> preparedValues = new HashMap<>();

    public EvaluationContext(Map<String, Object> inputValues) {
        this.inputValues = inputValues;
    }

    public Object getInputValue(String fieldKey) {
        return inputValues.get(fieldKey.replace("#", ""));
    }

    public void setPreparedValue(Long conditionId, Object value) {
        preparedValues.put(conditionId, value);
    }

    public Object getPreparedValue(Long conditionId) {
        return preparedValues.get(conditionId);
    }
}
