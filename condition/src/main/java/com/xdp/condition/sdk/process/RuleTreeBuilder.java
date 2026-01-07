package com.xdp.condition.sdk.process;

import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.process.impNode.ConditionNode;
import com.xdp.condition.sdk.process.impNode.GroupNode;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RuleTreeBuilder {

    /**
     * Build tất cả root nodes (depth = 0) cho một promotion
     * Một promotion có thể có NHIỀU roots
     */
    public List<RuleNode> buildRootNodes(Long promotionRuleId,
                                         Map<Long, List<RuleConditionDTO>> mapRuleCondition) {
        List<RuleConditionDTO> conditions = mapRuleCondition.get(promotionRuleId);
        if (conditions == null || conditions.isEmpty()) {
            throw new IllegalArgumentException("No conditions found for promotionRuleId: " + promotionRuleId);
        }

        // Tìm TẤT CẢ root nodes (depth = 0)
        List<RuleConditionDTO> roots = conditions.stream()
                .filter(c -> c.getDepth() == 0)
                .sorted(Comparator.comparing(RuleConditionDTO::getId))
                .collect(Collectors.toList());

        if (roots.isEmpty()) {
            throw new IllegalArgumentException("No root conditions found for promotionRuleId: " + promotionRuleId);
        }

        // Build từng root thành RuleNode
        return roots.stream()
                .map(root -> buildNode(root, conditions))
                .collect(Collectors.toList());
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
                    .collect(Collectors.toList());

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
