package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.dto.PromotionScore;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.observer.PriceConditionEvent;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.repository.PromotionRuleRepo;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Deprecated
@Service
@Slf4j
public class PromotionRuleService {

    @Autowired
    public PromotionRuleRepo repo;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;
    @Autowired
    private PromotionRuleEvaluationService promotionRuleEvaluationService;
    @Autowired
    private ConditionService conditionService;
    @Autowired
    private RuleConditionService ruleConditionService;

    public PromotionRuleDTO getById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).map(PromotionRule::toDTO).orElseThrow(() -> new EntityNotFoundException(PromotionRule.class, id));
    }

    public List<PromotionRuleDTO> getByIds(RequestContext context, List<Long> ids) {
        return repo.findByCompanyIdAndIdIn(context.getCompanyId(), ids).stream().map(PromotionRule::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public PromotionRuleDTO create(RequestContext context, PromotionRuleDTO condition) {
        valid(context, condition);
        PromotionRule promotionRule = PromotionRule.ofCreate(context, condition);
        repo.save(promotionRule);
        PriceConditionEvent event = new PriceConditionEvent(this, promotionRule);
        applicationEventPublisher.publishEvent(event);
        return promotionRule.toDTO();
    }

    public void valid(RequestContext context, PromotionRuleDTO condition) {
        if (condition.getCode() == null) throw new BusinessException(ConditionConstants.ValidationCode.code_invalid);
        if (condition.getName() == null) throw new BusinessException(ConditionConstants.ValidationCode.name_invalid);
        if (condition.getConfigs() == null || condition.getConfigs().isEmpty()) {
            throw new BusinessException(ConditionConstants.ValidationCode.config_invalid);
        }
    }

    @Transactional
    public PromotionRuleDTO update(RequestContext context, Long id, PromotionRuleDTO condition) {
        PromotionRule promotionRule = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(PromotionRule.class, id));
//        if (!promotionRule.getStatus().equals(ConditionConstants.ENTITY_DRAFT))
//            throw new BusinessException(ConditionConstants.ValidationCode.status_is_not_draft);
        promotionRule.setName(condition.getName());
        promotionRule.setFromDate(condition.getFromDate());
        promotionRule.setToDate(condition.getToDate());
        promotionRule.setStatus(condition.getStatus());
        promotionRule.setConfigs(condition.getConfigs());
        promotionRule.setTags(condition.getTags());
        repo.save(promotionRule);
        PriceConditionEvent event = new PriceConditionEvent(this, promotionRule);
        applicationEventPublisher.publishEvent(event);
        return promotionRule.toDTO();
    }

    public Page<PromotionRuleDTO> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String keyword = MapConditionUtils.getQueryLikeParam(request, "keyword");
        Integer status = MapConditionUtils.getInteger(request, "status", -1);
        return repo.search(context.getCompanyId(), keyword, status, pageable);
    }

    public List<PromotionScore> getPriority(RequestContext context, Map<String, Object> request) {
        Set<String> fieldKeys = request.keySet().stream().map("#"::concat).collect(Collectors.toSet());
        Map<String, List<ConditionDTO>> mapCondition = conditionService.getConditionByFieldKeys(context, fieldKeys);
        Map<Long, List<RuleConditionDTO>> mapRuleCondition = ruleConditionService.getRuleConditionDTOByFieldKey(context.getCompanyId(), fieldKeys);
        return promotionRuleEvaluationService.evaluateAllRules(request, mapCondition, mapRuleCondition);
    }
}
