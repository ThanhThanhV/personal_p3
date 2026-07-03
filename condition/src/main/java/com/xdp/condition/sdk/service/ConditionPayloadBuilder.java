package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.model.BusinessRuleConditionIndex;
import com.xdp.condition.sdk.repository.BusinessRuleConditionIndexRepo;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static java.util.stream.Collectors.groupingBy;

/**
 * Builds a flat payload from {@code business_rule_condition_index} rows for sending to event-builder.
 *
 * <p>Rules:
 * <ul>
 *   <li>Filter by {@code sourceType IN ("api", "custom")} — "input" scalar conditions are excluded</li>
 *   <li>Filter by {@code operator IN ("IN", "==")} — exclusion/range operators are not fetch params</li>
 *   <li>Group by {@code sourceCode} — this becomes the payload key (e.g. "itemIds", "siteCodes")</li>
 *   <li>Multiple rows with same sourceCode → merged into array; single row → scalar</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class ConditionPayloadBuilder {

    private final BusinessRuleConditionIndexRepo indexRepo;

    public JsonObject build(Long companyId, String refType, Long refId, Map<String, Object> overrides) {
        List<BusinessRuleConditionIndex> indexes =
            indexRepo.findByCompanyIdAndRefTypeAndRefIdAndStatus(companyId, refType, refId, 1);

        Map<String, List<BusinessRuleConditionIndex>> grouped = indexes.stream()
            .filter(i -> "api".equals(i.getSourceType()) || "custom".equals(i.getSourceType()))
            .filter(i -> Set.of("IN", "==", "!=", "NOT_IN").contains(i.getOperator()))
            .collect(groupingBy(BusinessRuleConditionIndex::getSourceCode));

        Map<String, Object> map = new LinkedHashMap<>();
        for (var entry : grouped.entrySet()) {
            List<BusinessRuleConditionIndex> group = entry.getValue();
            List<Object> values = group.stream()
                .flatMap(i -> extractValues(i).stream())
                .filter(Objects::nonNull)
                .toList();
            boolean isArrayOperator = group.stream()
                .anyMatch(i -> "IN".equals(i.getOperator()) || "NOT_IN".equals(i.getOperator()) || "NOT IN".equals(i.getOperator()));
            map.put(entry.getKey(), (isArrayOperator || values.size() > 1) ? values : values.get(0));
        }

        if (overrides != null) {
            overrides.forEach((k, v) -> { if (v != null) map.put(k, v); });
        }

        return new JsonObject(map);
    }

    public JsonObject build(Long companyId, String refType, Long refId) {
        return build(companyId, refType, refId, null);
    }

    /**
     * Extract one or more values from a single index row.
     * If valueText is a JSON array string (e.g. stored by multi-select UI), expand it.
     */
    private List<Object> extractValues(BusinessRuleConditionIndex idx) {
        if (idx.getValueNumber()  != null) return List.of(idx.getValueNumber());
        if (idx.getValueBoolean() != null) return List.of(idx.getValueBoolean());
        if (idx.getValueDate()    != null) return List.of(idx.getValueDate().toString());
        String text = idx.getValueText();
        if (text != null && text.startsWith("[") && text.endsWith("]")) {
            try {
                JsonArray arr = new JsonArray(text);
                return arr.stream().filter(Objects::nonNull).map(v -> (v)).toList();
            } catch (Exception ignored) {}
        }
        return text != null ? List.of(text) : List.of();
    }
}
