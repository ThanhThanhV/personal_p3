package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.UsedConditionKeyDTO;
import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleConditionUsageService {

    final BusinessRuleConditionRepo conditionRepo;
    final PriceRuleRepo priceRuleRepo;
    final DiscountRuleRepo discountRuleRepo;

    @Transactional(readOnly = true)
    public List<UsedConditionKeyDTO> getUsedKeys(
            RequestContext context,
            String refType,
            Long refId
    ) {
        List<Long> refIds = getFamilyIds(context.getCompanyId(), refType, refId);

        if (ObjectUtils.isEmpty(refIds)) {
            return List.of();
        }

        try (Stream<BusinessRuleCondition> stream =
                     conditionRepo.findUsedConditionKeysByRefs(
                             context.getCompanyId(),
                             refType,
                             refIds
                     )) {

            return stream
                    .map(c -> UsedConditionKeyDTO.builder()
                            .refId(c.getRefId())
                            .refType(c.getRefType())
                            .sourceApplication(c.getSourceApplication())
                            .sourceType(c.getSourceType())
                            .sourceCode(c.getSourceCode())
                            .fieldKey(c.getFieldKey())
                            .conditionId(c.getId())
                            .valueKey(c.getValueKey())
                            .operator(c.getOperator())
                            .build())
                    .toList();
        }
    }

    private List<Long> getFamilyIds(
            Long cid,
            String refType,
            Long refId
    ) {
        if (ConditionConstants.REF_PRICE_RULE.equals(refType)) {
            return priceRuleRepo.findFamilyIds(cid, refId);
        }

        if (ConditionConstants.REF_DISCOUNT_RULE.equals(refType)) {
            return discountRuleRepo.findFamilyIds(cid, refId);
        }

        return List.of(refId);
    }

}