package com.xdp.so.service.condition;
import com.xdp.so.repository.condition.RuleConditionRepo;
import com.xdp.so.repository.condition.PromotionRuleRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class RuleConditionService {

    @Autowired
    private RuleConditionRepo repo;
    @Autowired
    private PromotionRuleRepo promotionRuleRepo;

//    public void saveMappingCondition(PromotionRule promotionRule) {
//        Map<String, Object> config = promotionRule.getConfig();
//        List<PriceConditionMapping> mappings = new ArrayList<>();
//        if (config != null) {
//            if (config.get("condition") != null && config.get("condition") instanceof Map<?, ?> mapCondition) {
//                mapCondition.forEach((type, value) -> mappings.add(PriceConditionMapping.of(promotionRule.getCompanyId(), promotionRule.getCode(), ApplicationConstants.PriceConditionMappingType.condition.name(), type.toString(), value.toString())));
//            }
//        }
//        repo.deleteByPriceConditionCode(promotionRule.getCompanyId(), promotionRule.getCode());
//        repo.saveAll(mappings);
//    }


}
