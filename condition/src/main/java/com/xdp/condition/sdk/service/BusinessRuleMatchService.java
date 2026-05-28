package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.condition.sdk.utils.RuleConstants;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BusinessRuleMatchService {

    BusinessRuleConditionRepo conditionRepo;

    @Transactional(readOnly = true)
    public boolean matches(
            Long companyId,
            String refType,
            Long refId,
            Map<String, Object> fields
    ) {
        List<BusinessRuleCondition> conditions =
                conditionRepo.findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByDepthAscIdAsc(
                        companyId,
                        refType,
                        refId,
                        RuleConstants.ACTIVE
                );

        if (ObjectUtils.isEmpty(conditions)) {
            return true;
        }

        Map<Long, List<BusinessRuleCondition>> childrenMap = conditions.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(BusinessRuleCondition::getParentId));

        BusinessRuleCondition root = conditions.stream()
                .filter(c -> c.getParentId() == null)
                .findFirst()
                .orElse(null);

        if (root == null) {
            return true;
        }

        return evalNode(root, childrenMap, fields == null ? Map.of() : fields);
    }

    private boolean evalNode(
            BusinessRuleCondition node,
            Map<Long, List<BusinessRuleCondition>> childrenMap,
            Map<String, Object> fields
    ) {
        if ("condition".equalsIgnoreCase(node.getItemType())) {
            return evalCondition(node, fields);
        }

        List<BusinessRuleCondition> children =
                childrenMap.getOrDefault(node.getId(), List.of());

        String operator = Optional.ofNullable(node.getOperator()).orElse("AND");

        if ("OR".equalsIgnoreCase(operator)) {
            return children.stream()
                    .anyMatch(child -> evalNode(child, childrenMap, fields));
        }

        return children.stream()
                .allMatch(child -> evalNode(child, childrenMap, fields));
    }

    private boolean evalCondition(
            BusinessRuleCondition condition,
            Map<String, Object> fields
    ) {
        String fieldKey = normalizeKey(condition.getFieldKey());

        Object actual = fields.get(fieldKey);
        if (actual == null) {
            actual = fields.get(removePrefix(fieldKey));
        }

        if (actual == null) {
            return !Boolean.TRUE.equals(condition.getRequired());
        }

        Object expected = MapConditionUtils.parseJsonValue(condition.getValue());
        String operator = Optional.ofNullable(condition.getOperator()).orElse("=");

        return switch (operator) {
            case "=", "==" -> equalsValue(actual, expected);
            case "!=", "<>" -> !equalsValue(actual, expected);
            case "IN" -> inValue(actual, expected);
            case "NOT_IN" -> !inValue(actual, expected);
            default -> false;
        };
    }

    private boolean equalsValue(Object actual, Object expected) {
        return Objects.equals(String.valueOf(actual), String.valueOf(expected));
    }

    private boolean inValue(Object actual, Object expected) {
        Set<String> actualValues = flatten(actual)
                .map(String::valueOf)
                .collect(Collectors.toSet());

        Set<String> expectedValues = flatten(expected)
                .map(String::valueOf)
                .collect(Collectors.toSet());

        return actualValues.stream().anyMatch(expectedValues::contains);
    }

    private Stream<Object> flatten(Object value) {
        if (value == null) {
            return Stream.empty();
        }

        if (value instanceof Collection<?> collection) {
            return Arrays.stream(collection.toArray());
        }

        if (value.getClass().isArray()) {
            return Arrays.stream((Object[]) value);
        }

        return Stream.of(value);
    }

    private String normalizeKey(String key) {
        if (key == null) {
            return null;
        }
        return key.startsWith("#") ? key : "#" + key;
    }

    private String removePrefix(String key) {
        if (key == null) {
            return null;
        }
        return key.startsWith("#") ? key.substring(1) : key;
    }
}