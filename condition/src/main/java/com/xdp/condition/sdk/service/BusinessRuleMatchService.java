package com.xdp.condition.sdk.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Array;
import java.util.*;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BusinessRuleMatchService {

    final ObjectMapper objectMapper;
    BusinessRuleConditionRepo conditionRepo;

    @Transactional(readOnly = true)
    public boolean matches(
            Long companyId,
            String refType,
            Long refId,
            Map<String, Object> fields
    ) {
        Map<String, Object> safeFields = fields == null ? Map.of() : fields;

        try (Stream<BusinessRuleCondition> stream =
                     conditionRepo.findActiveConditions(
                             companyId,
                             refType,
                             refId
                     )) {

            List<BusinessRuleCondition> conditions = stream.toList();

            if (conditions.isEmpty()) {
                return true;
            }

            return conditions
                    .stream()
                    .allMatch(condition -> matchCondition(condition, safeFields));
        }
    }

    private boolean matchCondition(
            BusinessRuleCondition condition,
            Map<String, Object> fields
    ) {
        if (condition == null || ObjectUtils.isEmpty(condition.getFieldKey())) {
            return false;
        }

        String rawFieldKey = condition.getFieldKey();
        String fieldKey = normalizeFieldKey(rawFieldKey);

        if (ObjectUtils.isEmpty(fieldKey)) {
            return false;
        }

        Object rawValue = getFieldValue(fields, rawFieldKey, fieldKey);

        List<String> requestValues = toValues(rawValue);

        // Lay value, khong lay valueKey
        List<String> expectedValues = toExpectedValues(condition.getValue());

        if (requestValues.isEmpty() || expectedValues.isEmpty()) {
            return false;
        }

        String operator = normalizeOperator(condition.getOperator());

        return switch (operator) {
            case "=", "EQ", "IN" -> anyMatch(requestValues, expectedValues);
            case "!=", "NE", "NOT_IN" -> noneMatch(requestValues, expectedValues);
            default -> false;
        };
    }

    private Object getFieldValue(
            Map<String, Object> fields,
            String rawFieldKey,
            String normalizedFieldKey
    ) {
        if (fields == null || fields.isEmpty()) {
            return null;
        }

        if (fields.containsKey(normalizedFieldKey)) {
            return fields.get(normalizedFieldKey);
        }

        if (fields.containsKey(rawFieldKey)) {
            return fields.get(rawFieldKey);
        }

        String hashKey = "#" + normalizedFieldKey;
        if (fields.containsKey(hashKey)) {
            return fields.get(hashKey);
        }

        return null;
    }

    private List<String> toValues(Object value) {
        if (value == null) {
            return List.of();
        }

        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .filter(Objects::nonNull)
                    .map(this::normalizeValue)
                    .filter(Objects::nonNull)
                    .toList();
        }

        if (value.getClass().isArray()) {
            if (value instanceof Object[] array) {
                return Arrays.stream(array)
                        .filter(Objects::nonNull)
                        .map(this::normalizeValue)
                        .filter(Objects::nonNull)
                        .toList();
            }

            return primitiveArrayToValues(value);
        }

        String normalized = normalizeValue(value);

        return normalized == null
                ? List.of()
                : List.of(normalized);
    }

    private List<String> primitiveArrayToValues(Object array) {
        int length = Array.getLength(array);

        List<String> values = new ArrayList<>();

        for (int i = 0; i < length; i++) {
            Object item = Array.get(array, i);
            String normalized = normalizeValue(item);

            if (normalized != null) {
                values.add(normalized);
            }
        }

        return values;
    }

    private List<String> toExpectedValues(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }

        String raw = value.trim();

        // case JSON array: ["KH-00007","KH-00008"]
        if (raw.startsWith("[") && raw.endsWith("]")) {
            try {
                List<?> list = objectMapper.readValue(raw, List.class);

                return list.stream()
                        .filter(Objects::nonNull)
                        .map(Object::toString)
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .toList();
            } catch (Exception ignored) {
                // fallback split bên dưới
            }
        }

        // case JSON string: "KH-00007"
        if (raw.startsWith("\"") && raw.endsWith("\"")) {
            raw = raw.substring(1, raw.length() - 1);
        }

        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    private boolean anyMatch(
            List<String> requestValues,
            List<String> expectedValues
    ) {
        return requestValues.stream()
                .anyMatch(request -> expectedValues.stream()
                        .anyMatch(expected -> equalsNormalized(request, expected)));
    }

    private boolean noneMatch(
            List<String> requestValues,
            List<String> expectedValues
    ) {
        return requestValues.stream()
                .noneMatch(request -> expectedValues.stream()
                        .anyMatch(expected -> equalsNormalized(request, expected)));
    }

    private boolean equalsNormalized(
            String a,
            String b
    ) {
        if (a == null || b == null) {
            return false;
        }

        return a.equalsIgnoreCase(b);
    }

    private String normalizeOperator(String operator) {
        if (operator == null || operator.isBlank()) {
            return "=";
        }

        String op = operator.trim().toUpperCase();

        return switch (op) {
            case "==" -> "=";
            case "===" -> "=";
            default -> op;
        };
    }

    private String normalizeValue(Object value) {
        if (value == null) {
            return null;
        }

        return normalizeString(value.toString());
    }

    private String normalizeString(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isBlank()
                ? null
                : normalized;
    }

    private String normalizeFieldKey(String fieldKey) {
        if (fieldKey == null) {
            return null;
        }

        String key = fieldKey.trim();

        if (key.startsWith("#")) {
            key = key.substring(1);
        }

        return key;
    }

}