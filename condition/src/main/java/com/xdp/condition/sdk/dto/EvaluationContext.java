package com.xdp.condition.sdk.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Deprecated
@Data
public class EvaluationContext {
    private final Map<String, Object> inputValues;
    private final Map<Long, Object> preparedValues = new HashMap<>();
    private final Map<Long, List<String>> referValues = new HashMap<>();

    public EvaluationContext(Map<String, Object> inputValues) {
        this.inputValues = inputValues;
    }

    public Object getInputValue(String fieldKey) {
        return inputValues.get(fieldKey.replace("#", ""));
    }

    public void setPreparedValue(Long conditionId, Object value) {
        preparedValues.put(conditionId, value);
    }

    public void setReferValue(Long conditionId, List<String> value) {
        referValues.put(conditionId, value);
    }

    public Object getPreparedValue(Long conditionId) {
        return preparedValues.get(conditionId);
    }
}
