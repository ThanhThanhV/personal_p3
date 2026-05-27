package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.RuleItemTransactionConditionRepo;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleItemTransactionConditionService {

    private final RuleItemTransactionConditionRepo repo;

    @Transactional
    public void rebuild(
            RequestContext context,
            String refType,
            Long refId,
            List<RuleItemTransactionConditionDTO> DTOs
    ) {
        repo.deleteByCompanyIdAndRefTypeAndRefId(
                context.getCompanyId(), refType, refId
        );

        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        List<RuleItemTransactionCondition> entities = DTOs.stream()
                .map(RuleItemTransactionConditionDTO::toEntity)
                .peek(e -> {
                    e.setRefType(refType);
                    e.setRefId(refId);
                })
                .toList();

        validate(entities);

        repo.saveAll(
                entities.stream()
                        .map(e -> RuleItemTransactionCondition.ofCreate(context, e))
                        .toList()
        );
    }

    public List<RuleItemTransactionCondition> buildEntities(
            RequestContext context,
            String refType,
            Long refId,
            List<RuleItemTransactionConditionDTO> requests
    ) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<RuleItemTransactionCondition> entities = requests.stream()
                .map(RuleItemTransactionConditionDTO::toEntity)
                .peek(e -> {
                    e.setRefType(refType);
                    e.setRefId(refId);
                })
                .toList();

        validate(entities);

        return entities.stream()
                .map(e -> RuleItemTransactionCondition.ofCreate(context, e))
                .toList();
    }

    @Transactional
    public List<RuleItemTransactionCondition> saveAllBuilt(
            List<RuleItemTransactionCondition> entities
    ) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        return repo.saveAll(entities);
    }

    @Transactional(readOnly = true)
    public List<RuleItemTransactionConditionDTO> getByRef(
            RequestContext context,
            String refType,
            Long refId
    ) {
        return repo.findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
                        context.getCompanyId(), refType, refId, RuleConstants.ACTIVE
                )
                .stream()
                .map(RuleItemTransactionConditionDTO::of)
                .toList();
    }

    private void validate(List<RuleItemTransactionCondition> requests) {
        for (RuleItemTransactionCondition item : requests) {
            if (item.getConditionType() == null || item.getConditionType().isBlank()) {
                throw new BusinessException("transaction_condition_type_required");
            }

            if (item.getFromValue() == null) {
                throw new BusinessException("transaction_condition_from_required");
            }

            if (item.getToValue() != null && item.getToValue().compareTo(item.getFromValue()) < 0) {
                throw new BusinessException("transaction_condition_to_must_gte_from");
            }

            if (item.getActionValue() == null) {
                throw new BusinessException("transaction_condition_action_value_required");
            }
        }

        validateNoOverlap(requests);
    }

    private void validateNoOverlap(List<RuleItemTransactionCondition> DTOs) {
        Map<String, List<RuleItemTransactionCondition>> byType =
                DTOs.stream()
                        .collect(Collectors.groupingBy(RuleItemTransactionCondition::getConditionType));

        for (List<RuleItemTransactionCondition> group : byType.values()) {
            List<RuleItemTransactionCondition> sorted = group.stream()
                    .sorted(Comparator.comparing(RuleItemTransactionCondition::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleItemTransactionCondition previous = sorted.get(i - 1);
                RuleItemTransactionCondition current = sorted.get(i);

                if (previous.getToValue() == null) {
                    throw new BusinessException("transaction_condition_range_overlap");
                }

                if (current.getFromValue().compareTo(previous.getToValue()) <= 0) {
                    throw new BusinessException("transaction_condition_range_overlap");
                }
            }
        }
    }

}