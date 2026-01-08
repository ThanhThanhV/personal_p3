package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleActionDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.model.RuleAction;
import com.xdp.condition.sdk.repository.PromotionRuleRepo;
import com.xdp.condition.sdk.repository.RuleActionRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RuleActionService {

    @Autowired
    private RuleActionRepo repo;
    @Autowired
    private PromotionRuleRepo promotionRuleRepo;

    public RuleActionDTO get(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(),id).orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.entity_not_found)).toDTO();
    }

    public RuleActionDTO create(RequestContext context, RuleActionDTO request) {
        valid(context, request);
        RuleAction ruleAction = RuleAction.of(context, request);
        return repo.save(ruleAction).toDTO();
    }

    public RuleActionDTO update(RequestContext context, Long id, RuleActionDTO request) {
        valid(context, request);
        RuleAction ruleAction = repo.findByCompanyIdAndId(context.getCompanyId(),id).orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.entity_not_found));
        ruleAction.setType(request.getType());
        ruleAction.setDescription(request.getDescription());
        ruleAction.setDiscountType(request.getDiscountType());
        ruleAction.setDiscountValue(request.getDiscountValue());
        ruleAction.setItemGroup(request.getItemGroup());
        ruleAction.setItemPriceId(request.getItemPriceId());
        ruleAction.setModifiedDate(new Date());
        ruleAction.setUpdateBy(context.getRequester());
        return repo.save(ruleAction).toDTO();
    }

    public List<RuleAction> getList(RequestContext context, Long promotionRuleId,String discountType,String type){
        return repo.getList(context.getCompanyId(),promotionRuleId,type,discountType);
    }

    private void valid(RequestContext context, RuleActionDTO request) {
        if (request.getType() == null) throw new BusinessException("type is required");
        if (request.getPromotionRuleId() == null) throw new BusinessException("promotionRuleId is required");
        Optional<PromotionRule> optional = promotionRuleRepo.findByCompanyIdAndId(context.getCompanyId(), request.getPromotionRuleId());
        if (optional.isEmpty()) throw new BusinessException("promotionRuleId is invalid");
        PromotionRule promotionRule = optional.get();
//        if (!promotionRule.getStatus().equals(ConditionConstants.ENTITY_DRAFT)){
//            throw new BusinessException(ConditionConstants.ValidationCode.status_is_not_draft);
//        }
    }
}
