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
                    Map<String,Object> condition = (Map<String, Object>) object;
                    String expression = MapUtils.getString(condition, "expression");
                    List<String> fieldKeys = MapUtils.getObjectToList(condition,"fieldKeys");
                    Integer score = MapUtils.getInteger(condition,"score");
                    String description = MapUtils.getString(condition,"description");
                    RuleCondition ruleCondition = RuleCondition.of(promotionRule.getCompanyId(), promotionRule.getId(), score, expression, fieldKeys, description);
                    mappings.add(ruleCondition);
                });
            }
        }
        repo.deleteByPromotionRuleId(promotionRule.getCompanyId(), promotionRule.getId());
        repo.saveAll(mappings);
    }


}
