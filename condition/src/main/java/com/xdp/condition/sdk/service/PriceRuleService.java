package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceRuleDTO;
import com.xdp.condition.sdk.dto.PriceRuleLineDTO;
import com.xdp.condition.sdk.dto.projection.RuleListProjection;
import com.xdp.condition.sdk.dto.request.PriceRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.PriceRuleMatchRequest;
import com.xdp.condition.sdk.dto.response.PriceRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.dto.search.RuleTreeSearch;
import com.xdp.condition.sdk.handler.rule.price_rule.PriceRuleEngineHandler;
import com.xdp.condition.sdk.model.PriceRule;
import com.xdp.condition.sdk.model.PriceRuleLine;
import com.xdp.condition.sdk.repository.PriceRuleLineRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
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
public class PriceRuleService {

    final PriceRuleRepo priceRuleRepo;
    final PriceRuleLineRepo priceRuleLineRepo;
    final BusinessRuleConditionBuildService conditionBuildService;
    final RuleLineTierService transactionConditionService;
    final RuleTimeValidator ruleTimeValidator;
    final RuleConditionUniqueValidator conditionUniqueValidator;
    final PriceRuleEngineHandler priceRuleEngineHandler;

    @Transactional(readOnly = true)
    public List<RuleListProjection> listTree(
            RequestContext context,
            RuleTreeSearch search
    ) {
        RuleTreeSearch s = search == null ? new RuleTreeSearch() : search;
        try (Stream<RuleListProjection> stream = priceRuleRepo.listTree(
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
    public PriceRuleDTO create(RequestContext context, PriceRuleDTO dto) {
        PriceRule ruleRequest = dto.toEntity();

        validateRule(context, ruleRequest, null);

        conditionUniqueValidator.validate(
                context,
                ConditionConstants.REF_PRICE_RULE,
                null,
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        PriceRule entity = PriceRule.ofCreate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = priceRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                ConditionConstants.REF_PRICE_RULE,
                entity.getId(),
                entity.getConfigs()
        );

        saveItems(context, entity.getId(), dto.getItems());

        return get(context, entity.getId());
    }

    @Transactional
    public PriceRuleDTO update(RequestContext context, Long id, PriceRuleDTO dto) {
        PriceRule entity = priceRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found));

        PriceRule ruleRequest = dto.toEntity();
        ruleRequest.setId(id);

        validateRule(context, ruleRequest, entity);

        conditionUniqueValidator.validate(
                context,
                ConditionConstants.REF_PRICE_RULE,
                entity.getId(),
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        entity.ofUpdate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = priceRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                ConditionConstants.REF_PRICE_RULE,
                entity.getId(),
                entity.getConfigs()
        );

        priceRuleLineRepo.deleteByCompanyIdAndPriceRuleId(
                context.getCompanyId(),
                entity.getId()
        );

        saveItems(context, entity.getId(), dto.getItems());

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public PriceRuleDTO get(RequestContext context, Long id) {
        PriceRule entity = priceRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found));

        Map<String, Object> configs = conditionBuildService.buildConfigsFromDb(
                context.getCompanyId(),
                ConditionConstants.REF_PRICE_RULE,
                entity.getId()
        );

        List<PriceRuleLineDTO> items =
                priceRuleLineRepo.findByCompanyIdAndPriceRuleIdAndStatusOrderByPriorityDesc(
                                context.getCompanyId(),
                                entity.getId(),
                                ConditionConstants.ACTIVE
                        )
                        .stream()
                        .map(item -> PriceRuleLineDTO.of(
                                item,
                                transactionConditionService.getByRef(
                                        context,
                                        ConditionConstants.REF_PRICE_RULE_LINE,
                                        item.getId()
                                )
                        ))
                        .toList();

        return PriceRuleDTO.of(
                entity,
                configs != null ? configs : entity.getConfigs(),
                items
        );
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        PriceRule entity = priceRuleRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        priceRuleRepo.save(entity);
    }

    @Transactional(readOnly = true)
    public List<RuleMatchResponse> match(
            RequestContext context,
            PriceRuleMatchRequest request
    ) {
        return priceRuleEngineHandler.match(context, request);
    }

    @Transactional(readOnly = true)
    public List<PriceRuleApplyResponse> applyItems(
            RequestContext context,
            PriceRuleApplyItemsRequest request
    ) {
        return priceRuleEngineHandler.applyItems(context, request);
    }

    private void saveItems(RequestContext context, Long priceRuleId, List<PriceRuleLineDTO> DTOs) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        for (PriceRuleLineDTO dto : DTOs) {
            dto.setPriceRuleId(priceRuleId);

            PriceRuleLine entity = PriceRuleLine.ofCreate(context, dto.toEntity());
            entity = priceRuleLineRepo.save(entity);

            transactionConditionService.rebuild(
                    context,
                    ConditionConstants.REF_PRICE_RULE_LINE,
                    entity.getId(),
                    entity,
                    dto.getTransactionConditions()
            );
        }
    }

    private void validateRule(RequestContext context, PriceRule newEntity, PriceRule oldEntity) {
        if (ObjectUtils.isEmpty(newEntity.getCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_not_blank_code);
        }

        if (ObjectUtils.isEmpty(newEntity.getName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_not_blank_name);
        }

        // Cap nhap se xu ly Date
        if (ObjectUtils.isNotEmpty(oldEntity)) {
            validateChildren(context, newEntity);
        }

        ruleTimeValidator.validateRange(newEntity.getFromDate(), newEntity.getToDate());

        if (newEntity.getParentId() != null) {
            PriceRule parent = priceRuleRepo.findByCompanyIdAndId(
                            context.getCompanyId(),
                            newEntity.getParentId()
                    )
                    .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found_parent));

            ruleTimeValidator.validateInsideParent(newEntity, parent);
        }

        boolean overlap = priceRuleRepo.existsOverlap(
                context.getCompanyId(),
                newEntity.getParentId(),
                newEntity.getCode(),
                newEntity.getFromDate(),
                newEntity.getToDate(),
                oldEntity == null ? null : oldEntity.getId()
        );

        if (overlap) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_invalid_time_overlap);
        }
    }

    private void validateChildren(
            RequestContext context,
            PriceRule entity
    ) {
        List<PriceRule> children = priceRuleRepo.findActiveDescendants(
                context.getCompanyId(),
                entity.getId()
        );

        entity.validateParentDateContainsChildren(children);
    }

    private void prepareTreeFields(RequestContext context, PriceRule entity) {
        if (entity.getParentId() == null) {
            entity.setRootId(entity.getId());
            entity.setLevel(0);
            entity.setPath(String.valueOf(entity.getId()));
            return;
        }

        PriceRule parent = priceRuleRepo.findByCompanyIdAndId(
                        context.getCompanyId(),
                        entity.getParentId()
                )
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found_parent));

        entity.setRootId(parent.getRootId() == null ? parent.getId() : parent.getRootId());
        entity.setLevel(Optional.ofNullable(parent.getLevel()).orElse(0) + 1);
        entity.setPath(parent.getPath() + "." + entity.getId());
    }

}