package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.projection.RuleCandidateProjection;
import com.xdp.condition.sdk.repository.BusinessRuleConditionIndexRepo;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RuleCandidateService {

    BusinessRuleConditionIndexRepo indexRepo;

    public List<Long> findCandidateRuleIds(
            Long companyId,
            String refType,
            Map<String, Object> fields
    ) {
        if (fields == null || fields.isEmpty()) {
            return List.of();
        }

        Set<String> fieldKeys = fields.keySet()
                .stream()
                .filter(Objects::nonNull)
                .map(this::normalizeKey)
                .collect(Collectors.toSet());

        Set<String> fieldValues = fields.values()
                .stream()
                .filter(Objects::nonNull)
                .flatMap(this::flattenValue)
                .map(String::valueOf)
                .collect(Collectors.toSet());

        if (fieldKeys.isEmpty() || fieldValues.isEmpty()) {
            return List.of();
        }

        return indexRepo.findCandidatesByTextFields(
                        companyId,
                        refType,
                        fieldKeys,
                        fieldValues
                )
                .stream()
                .map(RuleCandidateProjection::getRefId)
                .toList();
    }

    private String normalizeKey(String key) {
        return key.startsWith("#") ? key : "#" + key;
    }

    private Stream<Object> flattenValue(Object value) {
        if (value instanceof Collection<?> collection) {
            return Arrays.stream(collection.toArray());
        }

        if (value != null && value.getClass().isArray()) {
            return Arrays.stream((Object[]) value);
        }

        return Stream.of(value);
    }

}