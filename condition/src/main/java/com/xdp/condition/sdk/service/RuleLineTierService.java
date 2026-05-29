package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.model.RuleLineTier;
import com.xdp.condition.sdk.repository.RuleLineTierRepo;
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
public class RuleLineTierService {

    private final RuleLineTierRepo repo;

    @Transactional
    public RuleLineTierDTO create(
            RequestContext context,
            RuleLineTierDTO dto
    ) {
        validateRef(dto.getRefType(), dto.getRefId());
        validateOne(dto);

        RuleLineTier entity = dto.toEntity();

        entity = repo.save(RuleLineTier.ofCreate(context, entity));

        return RuleLineTierDTO.of(entity);
    }

    @Transactional
    public RuleLineTierDTO update(
            RequestContext context,
            Long id,
            RuleLineTierDTO request
    ) {
        RuleLineTier entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        validateOne(request);

        entity.ofUpdate(context, request.toEntity());
        entity = repo.save(entity);

        return RuleLineTierDTO.of(entity);
    }

    @Transactional(readOnly = true)
    public RuleLineTierDTO get(
            RequestContext context,
            Long id
    ) {
        RuleLineTier entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        return RuleLineTierDTO.of(entity);
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        RuleLineTier entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.rule_item_trans_condition_not_found));

        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        repo.save(entity);
    }

    @Transactional(readOnly = true)
    public Optional<RuleLineTierDTO> findMatched(
            Long companyId,
            String refType,
            Long refId,
            String conditionType,
            BigDecimal actualValue
    ) {
        if (actualValue == null) {
            return Optional.empty();
        }

        return repo.findMatched(companyId, refType, refId, conditionType, actualValue)
                .stream()
                .findFirst()
                .map(RuleLineTierDTO::of);
    }

    private void validateRef(String refType, Long refId) {
        if (ObjectUtils.isEmpty(refType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_type);
        }
        if (ObjectUtils.isEmpty(refId)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_id);
        }
    }

    private void validateOne(RuleLineTierDTO dto) {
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
            List<RuleLineTierDTO> DTOs,
            Long itemRowIndex,
            ImportErrors errors
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        List<RuleLineTier> entities = new ArrayList<>();

        for (int i = 0; i < DTOs.size(); i++) {
            RuleLineTierDTO dto = DTOs.get(i);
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

    public List<RuleLineTier> buildEntitiesNoValidate(
            RequestContext context,
            String refType,
            Long refId,
            List<RuleLineTierDTO> DTOs
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return List.of();
        }

        return DTOs.stream()
                .map(RuleLineTierDTO::toEntity)
                .peek(e -> {
                    e.setRefType(refType);
                    e.setRefId(refId);
                })
                .map(e -> RuleLineTier.ofCreate(context, e))
                .toList();
    }

    @Transactional
    public List<RuleLineTier> saveAllBuilt(
            List<RuleLineTier> entities
    ) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }

        return repo.saveAll(entities);
    }

    private void validateNoOverlap(
            Long itemRowIndex,
            List<RuleLineTier> conditions,
            ImportErrors errors
    ) {
        Map<String, List<RuleLineTier>> byType =
                conditions.stream()
                        .filter(e -> ObjectUtils.isNotEmpty(e.getConditionType()))
                        .filter(e -> e.getFromValue() != null)
                        .collect(Collectors.groupingBy(RuleLineTier::getConditionType));

        for (Map.Entry<String, List<RuleLineTier>> entry : byType.entrySet()) {
            List<RuleLineTier> sorted = entry.getValue().stream()
                    .sorted(Comparator.comparing(RuleLineTier::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleLineTier previous = sorted.get(i - 1);
                RuleLineTier current = sorted.get(i);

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
            List<RuleLineTierDTO> DTOs
    ) {
        repo.deleteByCompanyIdAndRefTypeAndRefId(context.getCompanyId(), refType, refId);

        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        List<RuleLineTier> entities = DTOs.stream()
                .map(RuleLineTierDTO::toEntity)
                .peek(e -> {
                    e.setRefType(refType);
                    e.setRefId(refId);
                })
                .toList();

        validate(entities);

        repo.saveAll(
                entities.stream()
                        .map(e -> RuleLineTier.ofCreate(context, e))
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public List<RuleLineTierDTO> getByRef(
            RequestContext context,
            String refType,
            Long refId
    ) {
        return repo.findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
                        context.getCompanyId(), refType, refId, RuleConstants.ACTIVE
                )
                .stream()
                .map(RuleLineTierDTO::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<RuleLineTierDTO>> getByRefs(
            RequestContext context,
            String refType,
            Collection<Long> refIds
    ) {
        if (ObjectUtils.isEmpty(refIds)) {
            return Map.of();
        }

        try (Stream<RuleLineTier> stream = repo
                .findByCompanyIdAndRefTypeAndRefIdInAndStatusOrderByRefIdAscPriorityDescFromValueDesc(
                        context.getCompanyId(),
                        refType,
                        refIds,
                        RuleConstants.ACTIVE
                )
        ) {
            return stream
                    .map(RuleLineTierDTO::of)
                    .collect(Collectors.groupingBy(
                            RuleLineTierDTO::getRefId,
                            LinkedHashMap::new,
                            Collectors.toList()
                    ));
        }
    }

    private void validate(List<RuleLineTier> entities) {
        for (RuleLineTier item : entities) {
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

    private void validateNoOverlap(List<RuleLineTier> entities) {
        Map<String, List<RuleLineTier>> byType =
                entities.stream()
                        .collect(Collectors.groupingBy(RuleLineTier::getConditionType));

        for (List<RuleLineTier> group : byType.values()) {
            List<RuleLineTier> sorted = group.stream()
                    .sorted(Comparator.comparing(RuleLineTier::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleLineTier previous = sorted.get(i - 1);
                RuleLineTier current = sorted.get(i);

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