package com.xdp.so.service.condition;

import com.xdp.scm_so.sdk.dto.RuleConditionDTO;
import com.xdp.so.model.condition.PromotionRule;
import com.xdp.so.model.condition.RuleCondition;
import com.xdp.so.repository.condition.RuleConditionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class RuleConditionService {

    @Autowired
    private RuleConditionRepo repo;

    public void saveMappingCondition(PromotionRule promotionRule) {
        Map<String, Object> config = promotionRule.getConfigs();
        List<RuleCondition> mappings = new ArrayList<>();
        if (config != null) {
            if (config.get("conditions") != null && config.get("conditions") instanceof List<?> conditions) {
                conditions.forEach(object -> {
                    recursiveChild(promotionRule.getId(), promotionRule.getId(), null, 0, (Map<String, Object>) object, mappings);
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
