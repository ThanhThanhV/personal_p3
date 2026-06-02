package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.model.BusinessRuleConditionIndex;
import com.xdp.condition.sdk.repository.BusinessRuleConditionIndexRepo;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BusinessRuleConditionBuildService {

    private final BusinessRuleConditionRepo conditionRepo;
    private final BusinessRuleConditionIndexRepo indexRepo;

    @Transactional
    public void rebuildConditions(
            RequestContext context,
            String refType,
            Long refId,
            Map<String, Object> configs
    ) {
        conditionRepo.deleteByCompanyIdAndRefTypeAndRefId(
                context.getCompanyId(), refType, refId
        );
        indexRepo.deleteByCompanyIdAndRefTypeAndRefId(
                context.getCompanyId(), refType, refId
        );

        if (ObjectUtils.isEmpty(configs)) {
            return;
        }

        List<BusinessRuleCondition> conditions = new ArrayList<>();
        buildRecursive(context, refType, refId, null, 0, configs, conditions);
        conditionRepo.saveAll(conditions);

        List<BusinessRuleConditionIndex> indexes = conditions.stream()
                .filter(c -> ConditionConstants.NODE_CONDITION.equals(c.getItemType()))
                .flatMap(c -> buildIndexes(context, c).stream())
                .toList();

        indexRepo.saveAll(indexes);
    }

    @SuppressWarnings("unchecked")
    private void buildRecursive(
            RequestContext context,
            String refType,
            Long refId,
            Long parentId,
            Integer depth,
            Map<String, Object> node,
            List<BusinessRuleCondition> result
    ) {
        BusinessRuleCondition condition = BusinessRuleCondition.of(
                context.getCompanyId(),
                refType,
                refId,
                parentId,
                depth,
                node
        );

        result.add(condition);

        if (!ConditionConstants.NODE_GROUP.equals(condition.getItemType())) {
            return;
        }

        Object childrenObj = node.get("conditions");
        if (!(childrenObj instanceof List<?> children)) {
            return;
        }

        for (Object child : children) {
            if (child instanceof Map<?, ?> childMap) {
                buildRecursive(
                        context,
                        refType,
                        refId,
                        condition.getId(),
                        depth + 1,
                        (Map<String, Object>) childMap,
                        result
                );
            }
        }
    }

    private List<BusinessRuleConditionIndex> buildIndexes(
            RequestContext context,
            BusinessRuleCondition condition
    ) {
        Object value = MapConditionUtils.parseJsonValue(condition.getValue());

        if (value instanceof List<?> list) {
            return list.stream()
                    .map(v -> buildIndex(context, condition, v))
                    .toList();
        }

        return List.of(buildIndex(context, condition, value));
    }

    private BusinessRuleConditionIndex buildIndex(
            RequestContext context,
            BusinessRuleCondition condition,
            Object value
    ) {
        BusinessRuleConditionIndex index = BusinessRuleConditionIndex.of(context, condition);

        if (value == null) {
            return index;
        }

        String valueType = Optional.ofNullable(condition.getValueType())
                .orElse("string")
                .toLowerCase();

        switch (valueType) {
            case "number", "long", "integer", "decimal" -> index.setValueNumber(new BigDecimal(String.valueOf(value)));
            case "boolean" -> index.setValueBoolean(Boolean.parseBoolean(String.valueOf(value)));
            case "date", "datetime", "instant" -> {
                index.setValueText(String.valueOf(value));
                index.setValueDate(parseInstantSafe(String.valueOf(value)));
            }
            default -> index.setValueText(String.valueOf(value));
        }

        return index;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> buildConfigsFromDb(
            Long companyId,
            String refType,
            Long refId
    ) {
        List<BusinessRuleCondition> conditions =
                conditionRepo.findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByDepthAscIdAsc(
                        companyId, refType, refId, ConditionConstants.ACTIVE
                );

        if (conditions.isEmpty()) {
            return null;
        }

        Map<Long, List<BusinessRuleCondition>> childrenByParent = conditions.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(BusinessRuleCondition::getParentId));

        BusinessRuleCondition root = conditions.stream()
                .filter(c -> c.getParentId() == null)
                .findFirst()
                .orElse(null);

        return root == null ? null : toConfigNode(root, childrenByParent);
    }

    private Map<String, Object> toConfigNode(
            BusinessRuleCondition condition,
            Map<Long, List<BusinessRuleCondition>> childrenByParent
    ) {
        Map<String, Object> node = new LinkedHashMap<>();

        String id = condition.getValueKey();
        if (id != null && id.startsWith("#")) {
            id = id.substring(1);
        }

        node.put("id", id);
        node.put("key", id);
        node.put("originId", condition.getId());
        node.put("itemType", condition.getItemType());

        if (ConditionConstants.NODE_GROUP.equals(condition.getItemType())) {
            node.put("logicalOperator", condition.getOperator());

            List<Map<String, Object>> children =
                    childrenByParent.getOrDefault(condition.getId(), List.of())
                            .stream()
                            .map(child -> toConfigNode(child, childrenByParent))
                            .toList();

            node.put("conditions", children);
        } else {
            node.put("sourceApplication", condition.getSourceApplication());
            node.put("sourceType", condition.getSourceType());
            node.put("sourceCode", condition.getSourceCode());
            node.put("fieldKey", condition.getFieldKey());
            node.put("operator", condition.getOperator());
            node.put("valueType", condition.getValueType());
            node.put("value", MapConditionUtils.parseJsonValue(condition.getValue()));
            node.put("includeChildren", condition.isIncludeChildren());
            node.put("isMultiple", condition.isMultiple());
            node.put("required", condition.getRequired());
            node.put("score", condition.getScore());
        }

        if (condition.getExpression() != null) {
            node.put("expression", condition.getExpression());
        }

        return node;
    }

    private Instant parseInstantSafe(String value) {
        try {
            return Instant.parse(value);
        } catch (Exception ignored) {
            try {
                return OffsetDateTime
                        .parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ"))
                        .toInstant();
            } catch (Exception e) {
                return null;
            }
        }
    }

}