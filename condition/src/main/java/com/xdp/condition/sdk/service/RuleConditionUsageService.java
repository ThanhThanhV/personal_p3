package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.UsedConditionKeyDTO;
import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleConditionUsageService {

    private final BusinessRuleConditionRepo conditionRepo;

    @Transactional(readOnly = true)
    public List<UsedConditionKeyDTO> getUsedKeys(
            RequestContext context,
            String refType,
            Long refId
    ) {
        try (Stream<BusinessRuleCondition> stream = conditionRepo.findUsedConditionKeys(
                context.getCompanyId(),
                refType,
                refId
        )) {
            return stream
                    .map(c -> UsedConditionKeyDTO.builder()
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
}