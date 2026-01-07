package com.xdp.so.service.condition;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.service.PromotionRuleEvaluationService;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.so.model.condition.PromotionRule;
import com.xdp.so.observer.event.PriceConditionEvent;
import com.xdp.so.repository.condition.ConditionTypeRepo;
import com.xdp.so.repository.condition.PromotionRuleRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.scm_so.sdk.utils.MapUtils;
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

@Service
@Slf4j
public class PromotionRuleService {

    @Autowired
    private PromotionRuleRepo repo;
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
        if (condition.getCode() == null) throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (condition.getName() == null) throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
        if (condition.getConfigs() == null || condition.getConfigs().isEmpty()) {
            throw new BusinessException(ApplicationConstants.ValidationCode.config_invalid);
        }
    }

    @Transactional
    public PromotionRuleDTO update(RequestContext context, Long id, PromotionRuleDTO condition) {
        PromotionRule promotionRule = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(PromotionRule.class, id));
        if (promotionRule.getStatus().equals(ApplicationConstants.STATUS_NEW))
            throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
        promotionRule.setName(condition.getName());
        promotionRule.setFromDate(condition.getFromDate());
        promotionRule.setToDate(condition.getToDate());
        promotionRule.setStatus(condition.getStatus());
        promotionRule.setConfigs(condition.getConfigs());
        repo.save(promotionRule);
        PriceConditionEvent event = new PriceConditionEvent(this, promotionRule);
        applicationEventPublisher.publishEvent(event);
        return promotionRule.toDTO();
    }

    public Page<PromotionRuleDTO> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String keyword = MapUtils.getQueryLikeParam(request, "keyword");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.search(context.getCompanyId(), keyword, status, pageable);
    }

    public Object getPriority(RequestContext context, Map<String, Object> request) {
        Set<String> fieldKeys = request.keySet().stream().map("#"::concat).collect(Collectors.toSet());
        Map<String, List<ConditionDTO>> mapCondition = conditionService.getConditionByFieldKeys(context, fieldKeys);
        Map<Long, List<RuleConditionDTO>> mapRuleCondition = ruleConditionService.getRuleConditionDTOByFieldKey(context.getCompanyId(), fieldKeys);
        return promotionRuleEvaluationService.evaluateAllRules(request, mapCondition, mapRuleCondition);
    }
}
