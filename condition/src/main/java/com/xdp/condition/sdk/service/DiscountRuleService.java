package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.DiscountRuleDTO;
import com.xdp.condition.sdk.dto.DiscountRuleLineDTO;
import com.xdp.condition.sdk.dto.projection.DiscountRuleProjection;
import com.xdp.condition.sdk.dto.request.DiscountRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.DiscountRuleMatchRequest;
import com.xdp.condition.sdk.dto.response.DiscountRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.dto.search.RuleTreeSearch;
import com.xdp.condition.sdk.handler.rule.discount_rule.DiscountRuleEngineHandler;
import com.xdp.condition.sdk.model.DiscountRule;
import com.xdp.condition.sdk.model.DiscountRuleLine;
import com.xdp.condition.sdk.repository.DiscountRuleLineRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleTimeValidator;
import com.xdp.condition.sdk.utils.unique.RuleConditionUniqueValidator;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleService {

    final DiscountRuleRepo discountRuleRepo;
    final DiscountRuleLineRepo discountRuleLineRepo;
    final BusinessRuleConditionBuildService conditionBuildService;
    final RuleLineTierService transactionConditionService;
    final RuleTimeValidator ruleTimeValidator;
    final RuleConditionUniqueValidator conditionUniqueValidator;
    final DiscountRuleEngineHandler discountRuleEngineHandler;

    @Transactional(readOnly = true)
    public List<DiscountRuleProjection> listTree(
            RequestContext context,
            RuleTreeSearch search
    ) {
        RuleTreeSearch s = search == null ? new RuleTreeSearch() : search;
        try (Stream<DiscountRuleProjection> stream = discountRuleRepo.listTree(
                context.getCompanyId(),
                s.getKeyword(),
                s.getId(),
                s.getParentId(),
                s.getStatus(),
                s.getFromDate(),
                s.getToDate()
        )) {
            return stream.toList();
        }
    }

    @Transactional
    public DiscountRuleDTO create(RequestContext context, DiscountRuleDTO dto) {
        DiscountRule ruleRequest = dto.toEntity();

        validateRule(context, ruleRequest, null);

        conditionUniqueValidator.validate(
                context,
                ConditionConstants.REF_DISCOUNT_RULE,
                null,
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        DiscountRule entity = DiscountRule.ofCreate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = discountRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                ConditionConstants.REF_DISCOUNT_RULE,
                entity.getId(),
                entity.getConfigs()
        );

        saveItems(context, entity.getId(), dto.getItems());

        return get(context, entity.getId());
    }

    @Transactional
    public DiscountRuleDTO update(RequestContext context, Long id, DiscountRuleDTO dto) {
        DiscountRule entity = discountRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found));

        DiscountRule ruleRequest = dto.toEntity();
        ruleRequest.setId(id);

        validateRule(context, ruleRequest, entity);

        conditionUniqueValidator.validate(
                context,
                ConditionConstants.REF_DISCOUNT_RULE,
                entity.getId(),
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        entity.ofUpdate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = discountRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                ConditionConstants.REF_DISCOUNT_RULE,
                entity.getId(),
                entity.getConfigs()
        );

        discountRuleLineRepo.deleteByCompanyIdAndDiscountRuleId(
                context.getCompanyId(),
                entity.getId()
        );

        saveItems(context, entity.getId(), dto.getItems());

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public DiscountRuleDTO get(RequestContext context, Long id) {
        DiscountRule entity = discountRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found));

        Map<String, Object> configs = conditionBuildService.buildConfigsFromDb(
                context.getCompanyId(),
                ConditionConstants.REF_DISCOUNT_RULE,
                entity.getId()
        );

        List<DiscountRuleLineDTO> items =
                discountRuleLineRepo.findByCompanyIdAndDiscountRuleIdAndStatusOrderByPriorityDesc(
                                context.getCompanyId(),
                                entity.getId(),
                                ConditionConstants.ACTIVE
                        )
                        .stream()
                        .map(item -> DiscountRuleLineDTO.of(
                                item,
                                transactionConditionService.getByRef(
                                        context,
                                        ConditionConstants.REF_DISCOUNT_RULE_LINE,
                                        item.getId()
                                )
                        ))
                        .toList();

        return DiscountRuleDTO.of(
                entity,
                configs != null ? configs : entity.getConfigs(),
                items
        );
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DiscountRule entity = discountRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        discountRuleRepo.save(entity);
    }

    @Transactional(readOnly = true)
    public List<RuleMatchResponse> match(
            RequestContext context,
            DiscountRuleMatchRequest request
    ) {
        return discountRuleEngineHandler.match(context, request);
    }

    @Transactional(readOnly = true)
    public List<DiscountRuleApplyResponse> applyItems(
            RequestContext context,
            DiscountRuleApplyItemsRequest request
    ) {
        return discountRuleEngineHandler.applyItems(context, request);
    }

    private void saveItems(RequestContext context, Long discountRuleId, List<DiscountRuleLineDTO> DTOs) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        for (DiscountRuleLineDTO dto : DTOs) {
            dto.setDiscountRuleId(discountRuleId);

            DiscountRuleLine entity = DiscountRuleLine.ofCreate(context, dto.toEntity());
            entity = discountRuleLineRepo.save(entity);

            transactionConditionService.rebuild(
                    context,
                    ConditionConstants.REF_DISCOUNT_RULE_LINE,
                    entity.getId(),
                    entity,
                    dto.getTransactionConditions()
            );
        }
    }

    private void validateRule(RequestContext context, DiscountRule newEntity, DiscountRule oldEntity) {
        // Cap nhap se xu ly Date
        if (ObjectUtils.isNotEmpty(oldEntity)) {
            validateChildren(context, newEntity);
        }

        ruleTimeValidator.validateRange(newEntity.getFromDate(), newEntity.getToDate());

        if (newEntity.getParentId() != null) {
            DiscountRule parent = discountRuleRepo.findByCompanyIdAndId(
                            context.getCompanyId(),
                            newEntity.getParentId()
                    )
                    .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found_parent));

            ruleTimeValidator.validateInsideParent(newEntity, parent);
        }

        boolean overlap = discountRuleRepo.existsOverlap(
                context.getCompanyId(),
                newEntity.getParentId(),
                newEntity.getCode(),
                newEntity.getFromDate(),
                newEntity.getToDate(),
                oldEntity == null ? null : oldEntity.getId()
        );

        if (overlap) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_invalid_time_overlap);
        }
    }

    private void validateChildren(
            RequestContext context,
            DiscountRule entity
    ) {
        List<DiscountRule> children = discountRuleRepo.findActiveDescendants(
                context.getCompanyId(),
                entity.getId()
        );

        entity.validateParentDateContainsChildren(children);
    }


    private void prepareTreeFields(RequestContext context, DiscountRule entity) {
        if (entity.getParentId() == null) {
            entity.setRootId(entity.getId());
            entity.setLevel(0);
            entity.setPath(String.valueOf(entity.getId()));
            return;
        }

        DiscountRule parent = discountRuleRepo.findByCompanyIdAndId(
                        context.getCompanyId(),
                        entity.getParentId()
                )
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found_parent));

        entity.setRootId(parent.getRootId() == null ? parent.getId() : parent.getRootId());
        entity.setLevel(Optional.ofNullable(parent.getLevel()).orElse(0) + 1);
        entity.setPath(parent.getPath() + "." + entity.getId());
    }

}