package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.model.BaseRuleLine;
import com.xdp.condition.sdk.model.DiscountRuleLine;
import com.xdp.condition.sdk.model.PriceRuleLine;
import com.xdp.condition.sdk.model.RuleLineTier;
import com.xdp.condition.sdk.repository.RuleLineTierRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.ConditionConstants;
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
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RuleLineTierService {

    RuleLineTierRepo repo;

    @Transactional
    public RuleLineTierDTO create(
            RequestContext context,
            RuleLineTierDTO dto
    ) {
        validateRef(dto.getRefType(), dto.getRefId());

        RuleLineTier entity = dto.toEntity();
        normalize(entity);

        validateOne(entity);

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
                .orElseThrow(() -> new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_found
                ));

        RuleLineTier update = request.toEntity();
        normalize(update);
        validateOne(update);

        entity.ofUpdate(context, update);
        entity = repo.save(entity);

        return RuleLineTierDTO.of(entity);
    }

    @Transactional(readOnly = true)
    public RuleLineTierDTO get(
            RequestContext context,
            Long id
    ) {
        RuleLineTier entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_found
                ));

        return RuleLineTierDTO.of(entity);
    }

    @Transactional
    public void delete(
            RequestContext context,
            Long id
    ) {
        RuleLineTier entity = repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_found
                ));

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

        return repo.findMatched(
                        companyId,
                        normalizeRefType(refType),
                        refId,
                        normalizeConditionType(conditionType),
                        actualValue
                )
                .stream()
                .findFirst()
                .map(RuleLineTierDTO::of);
    }

    @Transactional
    public void rebuild(
            RequestContext context,
            String refType,
            Long refId,
            BaseRuleLine line,
            List<RuleLineTierDTO> DTOs
    ) {
        repo.deleteByCompanyIdAndRefTypeAndRefId(
                context.getCompanyId(),
                normalizeRefType(refType),
                refId
        );

        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        List<RuleLineTier> entities = DTOs.stream()
                .map(RuleLineTierDTO::toEntity)
                .peek(e -> {
                    e.setRefType(normalizeRefType(refType));
                    e.setRefId(refId);
                    normalizeByLine(e, line);
                })
                .toList();

        validate(entities);
        validateNoOverlap(entities);

        repo.saveAll(
                entities.stream()
                        .map(e -> RuleLineTier.ofCreate(context, e))
                        .toList()
        );
    }

    public List<RuleLineTier> buildEntitiesNoValidate(
            RequestContext context,
            String refType,
            Long refId,
            BaseRuleLine line,
            List<RuleLineTierDTO> DTOs
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return List.of();
        }

        return DTOs.stream()
                .map(RuleLineTierDTO::toEntity)
                .peek(e -> {
                    e.setRefType(normalizeRefType(refType));
                    e.setRefId(refId);
                    normalizeByLine(e, line);
                })
                .map(e -> RuleLineTier.ofCreate(context, e))
                .toList();
    }

    @Transactional
    public List<RuleLineTier> saveAllBuilt(
            List<RuleLineTier> entities
    ) {
        if (ObjectUtils.isEmpty(entities)) {
            return List.of();
        }

        validate(entities);
        validateNoOverlap(entities);

        return repo.saveAll(entities);
    }

    @Transactional(readOnly = true)
    public List<RuleLineTierDTO> getByRef(
            RequestContext context,
            String refType,
            Long refId
    ) {
        return repo.findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
                        context.getCompanyId(),
                        normalizeRefType(refType),
                        refId,
                        ConditionConstants.ACTIVE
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

        try (Stream<RuleLineTier> stream =
                     repo.findByCompanyIdAndRefTypeAndRefIdInAndStatusOrderByRefIdAscPriorityDescFromValueDesc(
                             context.getCompanyId(),
                             normalizeRefType(refType),
                             refIds,
                             ConditionConstants.ACTIVE
                     )) {

            return stream
                    .map(RuleLineTierDTO::of)
                    .collect(Collectors.groupingBy(
                            RuleLineTierDTO::getRefId,
                            LinkedHashMap::new,
                            Collectors.toList()
                    ));
        }
    }

    public void validateRows(
            List<RuleLineTierDTO> dtos,
            Long lineRowIndex,
            ImportErrors errors
    ) {
        if (ObjectUtils.isEmpty(dtos)) {
            return;
        }

        List<RuleLineTier> entities = new ArrayList<>();

        for (int i = 0; i < dtos.size(); i++) {
            RuleLineTierDTO dto = dtos.get(i);
            long rowIndex = buildTransactionRowIndex(lineRowIndex, i + 1);

            if (dto == null) {
                continue;
            }

            RuleLineTier entity = dto.toEntity();
            normalize(entity);
            entities.add(entity);

            validateRow(entity, rowIndex, errors);
        }

        validateNoOverlap(lineRowIndex, entities, errors);
    }

    private void validateRow(
            RuleLineTier entity,
            Long rowIndex,
            ImportErrors errors
    ) {
        if (ObjectUtils.isEmpty(entity.getConditionType())) {
            errors.addTransaction(
                    rowIndex,
                    "conditionType",
                    ConditionConstants.ValidationCode.rule_line_tier_not_blank_condition_type
            );
        }

        if (entity.getFromValue() == null) {
            errors.addTransaction(
                    rowIndex,
                    "fromValue",
                    ConditionConstants.ValidationCode.rule_line_tier_not_blank_from_value
            );
        }

        if (entity.getToValue() != null
                && entity.getFromValue() != null
                && entity.getToValue().compareTo(entity.getFromValue()) < 0) {
            errors.addTransaction(
                    rowIndex,
                    "toValue",
                    ConditionConstants.ValidationCode.rule_line_tier_equals_to_value_greater_from_value
            );
        }

        if (ObjectUtils.isEmpty(entity.getActionType())) {
            errors.addTransaction(
                    rowIndex,
                    "actionType",
                    ConditionConstants.ValidationCode.rule_line_tier_not_blank_action_type
            );
        }

        if (entity.getActionValue() == null) {
            errors.addTransaction(
                    rowIndex,
                    "actionValue",
                    ConditionConstants.ValidationCode.rule_line_tier_not_blank_action_value
            );
        }

        if (entity.getActionValue() != null
                && entity.getActionValue().compareTo(BigDecimal.ZERO) < 0) {
            errors.addTransaction(
                    rowIndex,
                    "actionValue",
                    ConditionConstants.ValidationCode.rule_line_tier_invalid_action_value_gte_zero
            );
        }

        if (ConditionConstants.PERCENT.equals(entity.getActionType())
                && entity.getActionValue() != null
                && entity.getActionValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            errors.addTransaction(
                    rowIndex,
                    "actionValue",
                    ConditionConstants.ValidationCode.rule_line_tier_invalid_action_value_percent_must_lte_100
            );
        }
    }

    private void validateRef(
            String refType,
            Long refId
    ) {
        if (ObjectUtils.isEmpty(refType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_type);
        }

        if (ObjectUtils.isEmpty(refId)) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_id);
        }
    }

    private void validateOne(RuleLineTier entity) {
        validate(List.of(entity));
    }

    private void validate(List<RuleLineTier> entities) {
        if (ObjectUtils.isEmpty(entities)) {
            return;
        }

        for (RuleLineTier item : entities) {
            if (ObjectUtils.isEmpty(item.getConditionType())) {
                throw new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_blank_condition_type
                );
            }

            if (!List.of(ConditionConstants.QUANTITY, ConditionConstants.AMOUNT)
                    .contains(item.getConditionType())) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_line_tier_invalid_condition_type);
            }

            if (item.getFromValue() == null) {
                throw new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_blank_from_value
                );
            }

            if (item.getToValue() != null
                    && item.getToValue().compareTo(item.getFromValue()) < 0) {
                throw new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_equals_to_value_greater_from_value
                );
            }

            if (ObjectUtils.isEmpty(item.getActionType())) {
                throw new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_blank_action_type
                );
            }

            if (!List.of(
                    ConditionConstants.PERCENT,
                    ConditionConstants.AMOUNT,
                    ConditionConstants.FIX_PRICE,
                    ConditionConstants.FIX_PRICE_VALUE,
                    ConditionConstants.PRICE_LIST
            ).contains(item.getActionType())) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_line_tier_invalid_action_type);
            }

            if (item.getActionValue() == null) {
                throw new BusinessException(
                        ConditionConstants.ValidationCode.rule_line_tier_not_blank_action_value
                );
            }

            if (item.getActionValue().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_line_tier_invalid_action_value_gte_zero);
            }

            if (ConditionConstants.PERCENT.equals(item.getActionType())
                    && item.getActionValue().compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new BusinessException(ConditionConstants.ValidationCode.rule_line_tier_invalid_action_value_percent_must_lte_100);
            }
        }
    }

    private void validateNoOverlap(List<RuleLineTier> entities) {
        Map<String, List<RuleLineTier>> byType =
                entities.stream()
                        .filter(e -> ObjectUtils.isNotEmpty(e.getConditionType()))
                        .filter(e -> e.getFromValue() != null)
                        .collect(Collectors.groupingBy(RuleLineTier::getConditionType));

        for (Map.Entry<String, List<RuleLineTier>> entry : byType.entrySet()) {
            List<RuleLineTier> sorted = entry.getValue()
                    .stream()
                    .sorted(Comparator.comparing(RuleLineTier::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleLineTier previous = sorted.get(i - 1);
                RuleLineTier current = sorted.get(i);

                if (previous.getToValue() == null
                        || current.getFromValue().compareTo(previous.getToValue()) <= 0) {
                    throw new BusinessException(
                            ConditionConstants.ValidationCode.rule_line_tier_invalid_range_value_overlap
                    );
                }
            }
        }
    }

    private void validateNoOverlap(
            Long lineRowIndex,
            List<RuleLineTier> entities,
            ImportErrors errors
    ) {
        Map<String, List<RuleLineTier>> byType =
                entities.stream()
                        .filter(e -> ObjectUtils.isNotEmpty(e.getConditionType()))
                        .filter(e -> e.getFromValue() != null)
                        .collect(Collectors.groupingBy(RuleLineTier::getConditionType));

        for (Map.Entry<String, List<RuleLineTier>> entry : byType.entrySet()) {
            List<RuleLineTier> sorted = entry.getValue()
                    .stream()
                    .sorted(Comparator.comparing(RuleLineTier::getFromValue))
                    .toList();

            for (int i = 1; i < sorted.size(); i++) {
                RuleLineTier previous = sorted.get(i - 1);
                RuleLineTier current = sorted.get(i);

                if (previous.getToValue() == null
                        || current.getFromValue().compareTo(previous.getToValue()) <= 0) {
                    errors.addTransaction(
                            lineRowIndex,
                            "transactionConditions",
                            "Khoảng điều kiện bậc thang bị giao nhau: " + entry.getKey()
                    );
                    break;
                }
            }
        }
    }

    private void normalizeByLine(
            RuleLineTier tier,
            BaseRuleLine line
    ) {
        normalize(tier);

        String lineConditionType = normalizeConditionType(line.getTransactionConditionType());

        if (ObjectUtils.isEmpty(tier.getConditionType())) {
            tier.setConditionType(lineConditionType);
        }

        if (!lineConditionType.equals(tier.getConditionType())) {
            throw new BusinessException(
                    ConditionConstants.ValidationCode.rule_line_tier_invalid_must_match_line_transaction_condition_type
            );
        }

        if (ObjectUtils.isEmpty(tier.getActionType())) {
            if (line instanceof PriceRuleLine priceLine) {
                tier.setActionType(normalizeActionType(priceLine.getPriceType()));
            } else if (line instanceof DiscountRuleLine discountLine) {
                tier.setActionType(normalizeActionType(discountLine.getDiscountType()));
            }
        }

        tier.setPriority(tier.getPriority() == null ? 0 : tier.getPriority());
    }

    private void normalize(RuleLineTier tier) {
        if (tier == null) {
            return;
        }

        tier.setRefType(normalizeRefType(tier.getRefType()));
        tier.setConditionType(normalizeConditionType(tier.getConditionType()));
        tier.setActionType(normalizeActionType(tier.getActionType()));
        tier.setPriority(tier.getPriority() == null ? 0 : tier.getPriority());

        if (tier.getConfigs() == null) {
            tier.setConfigs(new HashMap<>());
        }
    }

    private String normalizeRefType(String value) {
        return ObjectUtils.isEmpty(value)
                ? null
                : value.trim().toUpperCase();
    }

    private String normalizeActionType(String value) {
        return ObjectUtils.isEmpty(value)
                ? null
                : value.trim().toUpperCase();
    }

    private String normalizeConditionType(String value) {
        return ObjectUtils.isEmpty(value)
                ? ConditionConstants.QUANTITY
                : value.trim().toLowerCase();
    }

    private long buildTransactionRowIndex(
            Long lineRowIndex,
            int transactionIndex
    ) {
        return lineRowIndex * 1000 + transactionIndex;
    }

}