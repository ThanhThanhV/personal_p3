package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.RuleActionDTO;
import com.xdp.so.model.condition.PromotionRule;
import com.xdp.so.model.condition.RuleAction;
import com.xdp.so.repository.condition.PromotionRuleRepo;
import com.xdp.so.repository.condition.RuleActionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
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
        return repo.findByCompanyIdAndId(context.getCompanyId(),id).orElseThrow(() -> new BusinessException(ApplicationConstants.ValidationCode.entity_not_found)).toDTO();
    }

    public RuleActionDTO create(RequestContext context, RuleActionDTO request) {
        valid(context, request);
        RuleAction ruleAction = RuleAction.of(context, request);
        return repo.save(ruleAction).toDTO();
    }

    public RuleActionDTO update(RequestContext context, Long id, RuleActionDTO request) {
        valid(context, request);
        RuleAction ruleAction = repo.findByCompanyIdAndId(context.getCompanyId(),id).orElseThrow(() -> new BusinessException(ApplicationConstants.ValidationCode.entity_not_found));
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
        if (!promotionRule.getStatus().equals(ApplicationConstants.STATUS_NEW))
            throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
    }
}
