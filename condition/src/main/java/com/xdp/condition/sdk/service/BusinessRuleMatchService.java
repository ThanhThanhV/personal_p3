package com.xdp.condition.sdk.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.TextUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Array;
import java.math.BigDecimal;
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

            // Tim va lay duoc ra danh sach Dieu kien cua nghiep vu, bao gom cac config va cac cau hinh value
            List<BusinessRuleCondition> conditions = stream.toList();

            if (ObjectUtils.isEmpty(conditions)) {
                return false;
            }

            // Xu ly lay dieu kien va match dieu kien dung tu fields dong
            return conditions
                    .stream()
                    .allMatch(condition -> matchCondition(condition, safeFields));
        }
    }

    private boolean matchCondition(
            BusinessRuleCondition condition,
            Map<String, Object> fields
    ) {
        if (condition == null || ObjectUtils.isEmpty(condition.getSourceCode())) {
            return false;
        }

        String rawFieldCode = condition.getSourceCode();
        String fieldCode = TextUtils.fieldKey(rawFieldCode);

        if (ObjectUtils.isEmpty(fieldCode)) {
            return false;
        }

        // Lay ra duoc gia tri goc
        Object rawValue = getFieldValue(fields, rawFieldCode, fieldCode);

        // Convert sang Array
        List<String> requestValues = toValues(rawValue);

        // Lay value, khong lay valueKey
        List<String> expectedValues = toExpectedValues(condition.getValue());

        if (ObjectUtils.isEmpty(requestValues) || ObjectUtils.isEmpty(expectedValues)) {
            return false;
        }

        ConditionConstants.RuleConditionOperator operator =
                ConditionConstants.RuleConditionOperator.of(condition.getOperator());

        return switch (operator) {
            case EQ, IN -> anyMatch(requestValues, expectedValues);
            case NE, NOT_IN -> noneMatch(requestValues, expectedValues);
            case GT -> compare(requestValues, expectedValues) > 0;
            case GTE -> compare(requestValues, expectedValues) >= 0;
            case LT -> compare(requestValues, expectedValues) < 0;
            case LTE -> compare(requestValues, expectedValues) <= 0;
            case BETWEEN -> between(requestValues, expectedValues);
        };
    }

    private int compare(
            List<String> requestValues,
            List<String> expectedValues
    ) {
        if (ObjectUtils.isEmpty(requestValues) || ObjectUtils.isEmpty(expectedValues)) {
            return -1;
        }

        BigDecimal request = new BigDecimal(requestValues.getFirst());
        BigDecimal expected = new BigDecimal(expectedValues.getFirst());

        return request.compareTo(expected);
    }

    private boolean between(
            List<String> requestValues,
            List<String> expectedValues
    ) {
        if (ObjectUtils.isEmpty(requestValues) || expectedValues.size() < 2) {
            return false;
        }

        BigDecimal request = new BigDecimal(requestValues.getFirst());
        BigDecimal from = new BigDecimal(expectedValues.getFirst());
        BigDecimal to = new BigDecimal(expectedValues.get(1));

        return request.compareTo(from) >= 0 && request.compareTo(to) <= 0;
    }

    private Object getFieldValue(
            Map<String, Object> fields,
            String rawFieldCode,
            String normalizedFieldCode
    ) {
        if (fields == null || fields.isEmpty()) {
            return null;
        }

        if (fields.containsKey(normalizedFieldCode)) {
            return fields.get(normalizedFieldCode);
        }

        if (fields.containsKey(rawFieldCode)) {
            return fields.get(rawFieldCode);
        }

        String hashKey = "#" + normalizedFieldCode;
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
                    .map(TextUtils::value)
                    .filter(Objects::nonNull)
                    .toList();
        }

        if (value.getClass().isArray()) {
            if (value instanceof Object[] array) {
                return Arrays.stream(array)
                        .filter(Objects::nonNull)
                        .map(TextUtils::value)
                        .filter(Objects::nonNull)
                        .toList();
            }

            return primitiveArrayToValues(value);
        }

        String normalized = TextUtils.value(value);

        return normalized == null
                ? List.of()
                : List.of(normalized);
    }

    private List<String> primitiveArrayToValues(Object array) {
        int length = Array.getLength(array);

        List<String> values = new ArrayList<>();

        for (int i = 0; i < length; i++) {
            Object item = Array.get(array, i);
            String normalized = TextUtils.value(item);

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
                        .anyMatch(expected -> TextUtils.equalsIgnoreCase(request, expected)));
    }

    private boolean noneMatch(
            List<String> requestValues,
            List<String> expectedValues
    ) {
        return requestValues.stream()
                .noneMatch(request -> expectedValues.stream()
                        .anyMatch(expected -> TextUtils.equalsIgnoreCase(request, expected)));
    }

}