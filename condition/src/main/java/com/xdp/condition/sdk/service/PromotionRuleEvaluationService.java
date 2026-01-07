package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.*;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.process.RuleNode;
import com.xdp.condition.sdk.process.RuleTreeBuilder;
import com.xdp.condition.sdk.process.ValuePreparationStrategy;
import com.xdp.condition.sdk.process.ValuePreparationStrategyFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class PromotionRuleEvaluationService {

    @Autowired
    private RuleTreeBuilder treeBuilder;

    public List<PromotionScore> evaluateAllRules(Map<String, Object> inputData, Map<String, List<ConditionDTO>> mapCondition, Map<Long, List<RuleConditionDTO>> mapRuleCondition) {
        List<PromotionScore> results = new ArrayList<>();
        for (Long promotionRuleId : mapRuleCondition.keySet()) {
            try {
                PromotionScore score = evaluateRule(promotionRuleId, inputData,
                        mapCondition, mapRuleCondition);
                results.add(score);
            } catch (Exception e) {
                // Log error và continue
                results.add(PromotionScore.failed(promotionRuleId, e.getMessage()));
            }
        }
        // Sort by score descending
        results.sort(Comparator.comparing(PromotionScore::getScore).reversed());
        return results;
    }

    public PromotionScore evaluateFirstRule(Map<String, Object> inputData, Map<String, List<ConditionDTO>> mapCondition, Map<Long, List<RuleConditionDTO>> mapRuleCondition) {
        List<PromotionScore> results = evaluateAllRules(inputData, mapCondition, mapRuleCondition);
        return results.getFirst();
    }

    public PromotionScore evaluateRule(Long promotionRuleId, Map<String, Object> inputData, Map<String, List<ConditionDTO>> mapCondition, Map<Long, List<RuleConditionDTO>> mapRuleCondition) {
        // Step 1: Build rule tree
        RuleNode rootNode = treeBuilder.buildTree(promotionRuleId, mapRuleCondition);

        // Step 2: Prepare values (includeChildren expansion)
        EvaluationContext context = prepareEvaluationContext(
                inputData, mapCondition, mapRuleCondition.get(promotionRuleId));

        // Step 3: Evaluate tree
        EvaluationResult result = rootNode.evaluate(context);

        // Step 4: Return score
        return PromotionScore.builder()
                .promotionRuleId(promotionRuleId)
                .score(result.getScore())
                .passed(result.isPassed())
                .evaluationResult(result)
                .build();
    }

    private EvaluationContext prepareEvaluationContext(Map<String, Object> inputData, Map<String, List<ConditionDTO>> mapCondition, List<RuleConditionDTO> ruleConditions) {
        EvaluationContext context = new EvaluationContext(inputData);
        // Prepare value cho từng RuleConditionDTO
        for (RuleConditionDTO ruleConditionDTO : ruleConditions) {
            if (ConditionConstants.itemType.condition.name().equalsIgnoreCase(ruleConditionDTO.getItemType())) {
                ValuePreparationStrategy strategy = ValuePreparationStrategyFactory.getStrategy(ruleConditionDTO);
                Object preparedValue = strategy.prepareValue(ruleConditionDTO, mapCondition);
                context.setPreparedValue(ruleConditionDTO.getId(), preparedValue);
            }
        }
        return context;
    }
}
