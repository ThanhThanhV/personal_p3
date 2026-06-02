package com.xdp.condition.sdk.utils.unique;

import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleConditionUniqueValidator {

    private final BusinessRuleConditionRepo conditionRepo;
    private final PriceRuleRepo priceRuleRepo;
    private final DiscountRuleRepo discountRuleRepo;

    public void validate(
            RequestContext context,
            String refType,
            Long refId,
            Long parentId,
            Map<String, Object> configs
    ) {
        Set<ConditionUniqueKey> newKeys = extractKeys(configs);

        if (ObjectUtils.isEmpty(newKeys)) {
            return;
        }

        List<Long> familyIds = resolveFamilyIds(
                context.getCompanyId(),
                refType,
                refId,
                parentId
        );

        if (ObjectUtils.isEmpty(familyIds)) {
            return;
        }

        if (refId != null) {
            familyIds = familyIds.stream()
                    .filter(id -> !Objects.equals(id, refId))
                    .toList();
        }

        if (ObjectUtils.isEmpty(familyIds)) {
            return;
        }

        Set<ConditionUniqueKey> usedKeys =
                conditionRepo.findUsedConditionsByRefs(context.getCompanyId(), refType, familyIds)
                        .stream()
                        .map(ConditionUniqueKey::of)
                        .collect(Collectors.toSet());

        for (ConditionUniqueKey key : newKeys) {
            if (usedKeys.contains(key)) {
                throw new BusinessException("business_rule_condition_key_already_used_in_family");
            }
        }
    }

    private List<Long> resolveFamilyIds(
            Long cid,
            String refType,
            Long refId,
            Long parentId
    ) {
        if (refId != null) {
            return getFamilyIds(cid, refType, refId);
        }

        if (parentId != null) {
            return getFamilyIds(cid, refType, parentId);
        }

        return List.of();
    }

    private List<Long> getFamilyIds(
            Long cid,
            String refType,
            Long id
    ) {
        if (ConditionConstants.REF_PRICE_RULE.equals(refType)) {
            return priceRuleRepo.findFamilyIds(cid, id);
        }

        if (ConditionConstants.REF_DISCOUNT_RULE.equals(refType)) {
            return discountRuleRepo.findFamilyIds(cid, id);
        }

        return List.of();
    }

    @SuppressWarnings("unchecked")
    private Set<ConditionUniqueKey> extractKeys(Map<String, Object> configs) {
        if (configs == null || configs.isEmpty()) {
            return Set.of();
        }

        Set<ConditionUniqueKey> result = new LinkedHashSet<>();
        extractRecursive(configs, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private void extractRecursive(
            Map<String, Object> node,
            Set<ConditionUniqueKey> result
    ) {
        String itemType = MapConditionUtils.getString(node, "itemType", "group");

        if ("condition".equals(itemType)) {
            ConditionUniqueKey key = ConditionUniqueKey.of(node);

            if (key.getSourceApplication() != null
                    && key.getSourceType() != null
                    && key.getSourceCode() != null) {
                result.add(key);
            }

            return;
        }

        Object childrenObj = node.get("conditions");
        if (!(childrenObj instanceof List<?> children)) {
            return;
        }

        for (Object child : children) {
            if (child instanceof Map<?, ?> childMap) {
                extractRecursive((Map<String, Object>) childMap, result);
            }
        }
    }

}