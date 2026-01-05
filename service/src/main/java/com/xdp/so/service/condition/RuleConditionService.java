package com.xdp.so.service.condition;

import com.xdp.so.model.condition.PromotionRule;
import com.xdp.so.model.condition.RuleCondition;
import com.xdp.so.repository.condition.RuleConditionRepo;
import com.xdp.so.repository.condition.PromotionRuleRepo;
import com.xdp.so.utils.MapUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class RuleConditionService {

    @Autowired
    private RuleConditionRepo repo;
    @Autowired
    private PromotionRuleRepo promotionRuleRepo;

    public void saveMappingCondition(PromotionRule promotionRule) {
        Map<String, Object> config = promotionRule.getConfigs();
        List<RuleCondition> mappings = new ArrayList<>();
        if (config != null) {
            if (config.get("conditions") != null && config.get("conditions") instanceof List<?> conditions) {
                conditions.forEach(object -> {
                    recursiveChild(promotionRule.getId(), promotionRule.getId(), null, (Map<String, Object>) object, mappings);
                });
            }
        }
        repo.deleteByPromotionRuleId(promotionRule.getCompanyId(), promotionRule.getId());
        repo.saveAll(mappings);
    }

    private void recursiveChild(Long cid, Long promotionRuleId, Long parentId, Map<String, Object> condition, List<RuleCondition> saveAll) {
        RuleCondition ruleCondition = RuleCondition.of(cid, promotionRuleId, parentId, condition);
        saveAll.add(ruleCondition);
        if(condition.get("conditions") != null && condition.get("conditions") instanceof List<?> conditions){
            conditions.forEach(object -> {
                Map<String, Object> conditionChild = (Map<String, Object>) object;
                recursiveChild(cid, promotionRuleId, ruleCondition.getId(), conditionChild, saveAll);
            });
        }
    }
}
