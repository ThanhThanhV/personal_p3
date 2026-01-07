package com.xdp.condition.sdk.process;

import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.impNode.ConditionNode;
import com.xdp.condition.sdk.process.impNode.GroupNode;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class RuleTreeBuilder {

    public RuleNode buildTree(Long promotionRuleId,
                              Map<Long, List<RuleConditionDTO>> mapRuleCondition) {
        List<RuleConditionDTO> conditions = mapRuleCondition.get(promotionRuleId);
        if (conditions == null || conditions.isEmpty()) {
            throw new IllegalArgumentException("No conditions found for promotionRuleId: " + promotionRuleId);
        }

        // Tìm root node (depth = 0)
        RuleConditionDTO root = conditions.stream()
                .filter(c -> c.getDepth() == 0)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No root condition found"));

        // Build từ root
        return buildNode(root, conditions);
    }

    private RuleNode buildNode(RuleConditionDTO dto, List<RuleConditionDTO> allConditions) {
        if ("condition".equalsIgnoreCase(dto.getItemType())) {
            return new ConditionNode(dto);
        } else if ("group".equalsIgnoreCase(dto.getItemType())) {
            GroupNode groupNode = new GroupNode(dto);

            // Tìm các children
            List<RuleConditionDTO> children = allConditions.stream()
                    .filter(c -> dto.getId().equals(c.getParentId()))
                    .sorted(Comparator.comparing(RuleConditionDTO::getId))
                    .toList();

            // Recursively build children
            for (RuleConditionDTO child : children) {
                groupNode.addChild(buildNode(child, allConditions));
            }

            return groupNode;
        } else {
            throw new IllegalArgumentException("Unknown itemType: " + dto.getItemType());
        }
    }
}
