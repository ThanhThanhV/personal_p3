package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceRuleDTO;
import com.xdp.condition.sdk.dto.PriceRuleItemDTO;
import com.xdp.condition.sdk.dto.projection.RuleListProjection;
import com.xdp.condition.sdk.dto.request.PriceRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.PriceRuleMatchRequest;
import com.xdp.condition.sdk.dto.response.PriceRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.dto.search.RuleTreeSearch;
import com.xdp.condition.sdk.handler.rule.price_rule.PriceRuleEngineHandler;
import com.xdp.condition.sdk.model.PriceRule;
import com.xdp.condition.sdk.model.PriceRuleItem;
import com.xdp.condition.sdk.repository.PriceRuleItemRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleConstants;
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
    final PriceRuleItemRepo priceRuleItemRepo;
    final BusinessRuleConditionBuildService conditionBuildService;
    final RuleItemTransactionConditionService transactionConditionService;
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
                RuleConstants.REF_PRICE_RULE,
                null,
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        PriceRule entity = PriceRule.ofCreate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = priceRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                RuleConstants.REF_PRICE_RULE,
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
                RuleConstants.REF_PRICE_RULE,
                entity.getId(),
                ruleRequest.getParentId(),
                ruleRequest.getConfigs()
        );

        entity.ofUpdate(context, ruleRequest);
        prepareTreeFields(context, entity);

        entity = priceRuleRepo.save(entity);

        conditionBuildService.rebuildConditions(
                context,
                RuleConstants.REF_PRICE_RULE,
                entity.getId(),
                entity.getConfigs()
        );

        priceRuleItemRepo.deleteByCompanyIdAndPriceRuleId(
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
                RuleConstants.REF_PRICE_RULE,
                entity.getId()
        );

        List<PriceRuleItemDTO> items =
                priceRuleItemRepo.findByCompanyIdAndPriceRuleIdAndStatusOrderByPriorityDesc(
                                context.getCompanyId(),
                                entity.getId(),
                                RuleConstants.ACTIVE
                        )
                        .stream()
                        .map(item -> PriceRuleItemDTO.of(
                                item,
                                transactionConditionService.getByRef(
                                        context,
                                        RuleConstants.REF_PRICE_RULE_ITEM,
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

    private void saveItems(RequestContext context, Long priceRuleId, List<PriceRuleItemDTO> items) {
        if (items == null || items.isEmpty()) {
            return;
        }

        for (PriceRuleItemDTO dto : items) {
            dto.setPriceRuleId(priceRuleId);

            PriceRuleItem item = PriceRuleItem.ofCreate(context, dto.toEntity());
            item = priceRuleItemRepo.save(item);

            transactionConditionService.rebuild(
                    context,
                    RuleConstants.REF_PRICE_RULE_ITEM,
                    item.getId(),
                    dto.getTransactionConditions()
            );
        }
    }

    private void validateRule(RequestContext context, PriceRule request, PriceRule oldEntity) {
        if (ObjectUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_not_blank_code);
        }

        if (ObjectUtils.isEmpty(request.getName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_not_blank_name);
        }

        ruleTimeValidator.validateRange(request.getFromDate(), request.getToDate());

        if (request.getParentId() != null) {
            PriceRule parent = priceRuleRepo.findByCompanyIdAndId(
                            context.getCompanyId(),
                            request.getParentId()
                    )
                    .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found_parent));

            ruleTimeValidator.validateInsideParent(request, parent);
        }

        boolean overlap = priceRuleRepo.existsOverlap(
                context.getCompanyId(),
                request.getParentId(),
                request.getCode(),
                request.getFromDate(),
                request.getToDate(),
                oldEntity == null ? null : oldEntity.getId()
        );

        if (overlap) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_invalid_time_overlap);
        }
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