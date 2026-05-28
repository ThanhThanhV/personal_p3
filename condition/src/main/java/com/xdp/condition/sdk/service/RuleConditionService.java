package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.model.RuleCondition;
import com.xdp.condition.sdk.repository.PromotionRuleRepo;
import com.xdp.condition.sdk.repository.RuleConditionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Deprecated
@Service
@Slf4j
public class RuleConditionService {

    @Autowired
    private RuleConditionRepo repo;
    @Autowired
    private PromotionRuleRepo promotionRuleRepo;

    public void reRunSave(Long cid, Map<String,Object> request) {
        List<Long> promotionRuleIds = new ArrayList<>();
        if(request.get("ids") != null && request.get("ids") instanceof List<?> list){
            promotionRuleIds.addAll(list.stream().map(item -> Long.parseLong(item.toString())).toList());
        }
        if(request.get("id") != null && request.get("id") instanceof Long id){
            promotionRuleIds.add(id);
        }
        List<PromotionRule> list = promotionRuleRepo.findByCompanyIdAndIdIn(cid,promotionRuleIds);
        list.forEach(this::saveMappingCondition);
    }

    public void saveMappingCondition(PromotionRule promotionRule) {
        Map<String, Object> config = promotionRule.getConfigs();
        List<RuleCondition> mappings = new ArrayList<>();
        if (config != null) {
            if (config.get("conditions") != null && config.get("conditions") instanceof List<?> conditions) {
                conditions.forEach(object -> {
                    recursiveChild(promotionRule.getCompanyId(), promotionRule.getId(), null, 0, (Map<String, Object>) object, mappings);
                });
            }
        }
        repo.deleteByPromotionRuleId(promotionRule.getCompanyId(), promotionRule.getId());
        repo.saveAll(mappings);
    }

    private void recursiveChild(Long cid, Long promotionRuleId, Long parentId, Integer dept, Map<String, Object> condition, List<RuleCondition> saveAll) {
        RuleCondition ruleCondition = RuleCondition.of(cid, promotionRuleId, parentId, dept, condition);
        saveAll.add(ruleCondition);
        if (condition.get("conditions") != null && condition.get("conditions") instanceof List<?> conditions) {
            Integer deptChild = dept + 1;
            conditions.forEach(object -> {
                Map<String, Object> conditionChild = (Map<String, Object>) object;
                recursiveChild(cid, promotionRuleId, ruleCondition.getId(), deptChild, conditionChild, saveAll);
            });
        }
    }

    public Map<Long, List<RuleConditionDTO>> getRuleConditionDTOByFieldKey(Long cid, Collection<String> fieldKeys) {
        return repo.getByFieldKey(cid, fieldKeys).stream().collect(Collectors.groupingBy(RuleConditionDTO::getPromotionRuleId));
    }
}
