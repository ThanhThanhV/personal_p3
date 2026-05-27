package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.RuleItemTransactionConditionRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleItemTransactionConditionService {

    private final RuleItemTransactionConditionRepo repo;

    public void validateRows(
            List<RuleItemTransactionConditionDTO> DTOs,
            Long itemRowIndex,
            ImportErrors errors
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        List<RuleItemTransactionCondition> entities = new ArrayList<>();

        for (int i = 0; i < DTOs.size(); i++) {
            RuleItemTransactionConditionDTO dto = DTOs.get(i);
            long transactionRowIndex = buildTransactionRowIndex(itemRowIndex, i + 1);

            if (dto == null) {
                /*errors.addTransaction(
                        transactionRowIndex,
                        "transactionConditions",
                        "Điều kiện bậc thang không được để trống"
                );*/
                continue;
            }

            if (ObjectUtils.isEmpty(dto.getConditionType())) {
                errors.addTransaction(
                        transactionRowIndex,
                        "conditionType",
                        ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_condition_type
                );
            }

            if (dto.getFromValue() == null) {
                errors.addTransaction(
                        transactionRowIndex,
                        "fromValue",
                        ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_from_value
                );
            }

            if (dto.getToValue() != null
                    && dto.getFromValue() != null
                    && dto.getToValue().compareTo(dto.getFromValue()) < 0) {
                errors.addTransaction(
                        transactionRowIndex,
                        "toValue",
                        ConditionConstants.ValidationCode.rule_item_trans_condition_equals_to_value_greater_from_value
                );
            }

            if (dto.getActionValue() == null) {
                errors.addTransaction(
                        transactionRowIndex,
                        "actionValue",
                        ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_action_value
                );
            }

            if (ObjectUtils.isEmpty(dto.getActionType())) {
                errors.addTransaction(
                        transactionRowIndex,
                        "actionType",
                        ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_action_type
                );
            }

            entities.add(dto.toEntity());
        }

        validateNoOverlap(itemRowIndex, entities, errors);
    }

    public List<RuleItemTransactionCondition> buildEntitiesNoValidate(
            RequestContext context,
            String refType,
            Long refId,
            List<RuleItemTransactionConditionDTO> DTOs
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return List.of();
        }

        return DTOs.stream()
                .map(RuleItemTransactionConditionDTO::toEntity)
                .peek(e -> {
                    e.setRefType(refType);
                    e.setRefId(refId);
                })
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

    private void validateNoOverlap(
            Long itemRowIndex,
            List<RuleItemTransactionCondition> conditions,
            ImportErrors errors
    ) {
        Map<String, List<RuleItemTransactionCondition>> byType =
                conditions.stream()
                        .filter(e -> ObjectUtils.isNotEmpty(e.getConditionType()))
                        .filter(e -> e.getFromValue() != null)
                        .collect(Collectors.groupingBy(RuleItemTransactionCondition::getConditionType));

        for (Map.Entry<String, List<RuleItemTransactionCondition>> entry : byType.entrySet()) {
            List<RuleItemTransactionCondition> sorted = entry.getValue().stream()
                    .sorted(Comparator.comparing(RuleItemTransactionCondition::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleItemTransactionCondition previous = sorted.get(i - 1);
                RuleItemTransactionCondition current = sorted.get(i);

                if (previous.getToValue() == null
                        || current.getFromValue().compareTo(previous.getToValue()) <= 0) {
                    errors.addTransaction(
                            itemRowIndex,
                            "transactionConditions",
                            "Khoảng điều kiện bậc thang bị giao nhau: " + entry.getKey()
                    );
                    break;
                }
            }
        }
    }

    private long buildTransactionRowIndex(Long itemRowIndex, int transactionIndex) {
        return itemRowIndex * 1000 + transactionIndex;
    }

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