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

    public List<PromotionScore> evaluateAllRules(
            Map<String, Object> inputData,
            Map<String, List<ConditionDTO>> mapCondition,
            Map<Long, List<RuleConditionDTO>> mapRuleCondition) {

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

    public PromotionScore evaluateRule(
            Long promotionRuleId,
            Map<String, Object> inputData,
            Map<String, List<ConditionDTO>> mapCondition,
            Map<Long, List<RuleConditionDTO>> mapRuleCondition) {

        // Step 1: Build TẤT CẢ root nodes (depth=0)
        List<RuleNode> rootNodes = treeBuilder.buildRootNodes(promotionRuleId, mapRuleCondition);

        // Step 2: Prepare values (includeChildren expansion)
        EvaluationContext context = prepareEvaluationContext(
                inputData, mapCondition, mapRuleCondition.get(promotionRuleId));

        // Step 3: Evaluate TẤT CẢ roots và tính tổng score
        List<EvaluationResult> rootResults = new ArrayList<>();
        int totalScore = 0;

        for (RuleNode rootNode : rootNodes) {
            EvaluationResult result = rootNode.evaluate(context);
            rootResults.add(result);

            // Cộng score nếu root này pass
            // Nếu root fail → score = 0, không ảnh hưởng tổng
            totalScore += result.getScore();
        }

        // Step 4: Return tổng score
        // Promotion passed = có ít nhất 1 root passed
        boolean anyRootPassed = rootResults.stream().anyMatch(EvaluationResult::isPassed);

        return PromotionScore.builder()
                .promotionRuleId(promotionRuleId)
                .score(totalScore)
                .passed(anyRootPassed)
                .rootResults(rootResults) // Lưu kết quả từng root
                .build();
    }

    private EvaluationContext prepareEvaluationContext(
            Map<String, Object> inputData,
            Map<String, List<ConditionDTO>> mapCondition,
            List<RuleConditionDTO> ruleConditions) {

        EvaluationContext context = new EvaluationContext(inputData);

        // Prepare value cho từng RuleConditionDTO
        for (RuleConditionDTO condition : ruleConditions) {
            if ("condition".equalsIgnoreCase(condition.getItemType())) {
                ValuePreparationStrategy strategy = ValuePreparationStrategyFactory.getStrategy(condition);
                Object preparedValue = strategy.prepareValue(condition, mapCondition);
                context.setPreparedValue(condition.getId(), preparedValue);
            }
        }

        return context;
    }
}
