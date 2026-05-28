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

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RuleItemTransactionConditionService {

    private final RuleItemTransactionConditionRepo repo;

    @Transactional
    public RuleItemTransactionConditionDTO create(
            RequestContext context,
            RuleItemTransactionConditionDTO dto
    ) {
        validateRef(dto.getRefType(), dto.getRefId());
        validateOne(dto);

        RuleItemTransactionCondition entity = dto.toEntity();

        entity = repo.save(RuleItemTransactionCondition.ofCreate(context, entity));

        return RuleItemTransactionConditionDTO.of(entity);
    }

    @Transactional
    public RuleItemTransactionConditionDTO update(
            RequestContext context,
            Long id,
            RuleItemTransactionConditionDTO request
    ) {
        RuleItemTransactionCondition entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        validateOne(request);

        entity.ofUpdate(context, request.toEntity());
        entity = repo.save(entity);

        return RuleItemTransactionConditionDTO.of(entity);
    }

    @Transactional(readOnly = true)
    public RuleItemTransactionConditionDTO get(
            RequestContext context,
            Long id
    ) {
        RuleItemTransactionCondition entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        return RuleItemTransactionConditionDTO.of(entity);
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        RuleItemTransactionCondition entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        repo.save(entity);
    }

    @Transactional(readOnly = true)
    public Optional<RuleItemTransactionConditionDTO> findMatched(
            Long companyId,
            String refType,
            Long refId,
            String conditionType,
            BigDecimal actualValue
    ) {
        if (actualValue == null) {
            return Optional.empty();
        }

        return repo.findMatched(
                        companyId,
                        refType,
                        refId,
                        conditionType,
                        actualValue
                )
                .stream()
                .findFirst()
                .map(RuleItemTransactionConditionDTO::of);
    }

    private void validateRef(String refType, Long refId) {
        if (ObjectUtils.isEmpty(refType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_type);
        }
        if (ObjectUtils.isEmpty(refId)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_id);
        }
    }

    private void validateOne(RuleItemTransactionConditionDTO dto) {
        if (dto == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_row);
        }

        if (ObjectUtils.isEmpty(dto.getConditionType())) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_condition_type);
        }

        if (dto.getFromValue() == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_from_value);
        }

        if (dto.getToValue() != null
                && dto.getToValue().compareTo(dto.getFromValue()) < 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_equals_to_value_greater_from_value);
        }

        if (ObjectUtils.isEmpty(dto.getActionType())) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_action_type);
        }

        if (ObjectUtils.isEmpty(dto.getActionValue())) {
            throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_action_value);
        }
    }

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

    @Transactional(readOnly = true)
    public Map<Long, List<RuleItemTransactionConditionDTO>> getByRefs(
            RequestContext context,
            String refType,
            Collection<Long> refIds
    ) {
        if (ObjectUtils.isEmpty(refIds)) {
            return Map.of();
        }

        try (Stream<RuleItemTransactionCondition> stream = repo
                .findByCompanyIdAndRefTypeAndRefIdInAndStatusOrderByRefIdAscPriorityDescFromValueDesc(
                        context.getCompanyId(),
                        refType,
                        refIds,
                        RuleConstants.ACTIVE
                )
        ) {
            return stream
                    .map(RuleItemTransactionConditionDTO::of)
                    .collect(Collectors.groupingBy(
                            RuleItemTransactionConditionDTO::getRefId,
                            LinkedHashMap::new,
                            Collectors.toList()
                    ));
        }
    }

    private void validate(List<RuleItemTransactionCondition> entities) {
        for (RuleItemTransactionCondition item : entities) {
            if (ObjectUtils.isEmpty(item.getConditionType())) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_condition_type);
            }

            if (item.getFromValue() == null) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_from_value);
            }

            if (item.getToValue() != null && item.getToValue().compareTo(item.getFromValue()) < 0) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_equals_to_value_greater_from_value);
            }

            if (item.getActionValue() == null) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_blank_action_value);
            }
        }

        validateNoOverlap(entities);
    }

    private void validateNoOverlap(List<RuleItemTransactionCondition> entities) {
        Map<String, List<RuleItemTransactionCondition>> byType =
                entities.stream()
                        .collect(Collectors.groupingBy(RuleItemTransactionCondition::getConditionType));

        for (List<RuleItemTransactionCondition> group : byType.values()) {
            List<RuleItemTransactionCondition> sorted = group.stream()
                    .sorted(Comparator.comparing(RuleItemTransactionCondition::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleItemTransactionCondition previous = sorted.get(i - 1);
                RuleItemTransactionCondition current = sorted.get(i);

                if (previous.getToValue() == null) {
                    throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_invalid_range_value_overlap);
                }

                if (current.getFromValue().compareTo(previous.getToValue()) <= 0) {
                    throw new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_invalid_range_value_overlap);
                }
            }
        }
    }

}