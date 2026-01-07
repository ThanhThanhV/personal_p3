package com.xdp.condition.sdk.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PromotionScore {
    private Long promotionRuleId;
    private int score;
    private int maxPossibleScore; // Max score có thể đạt được (từ getScore())
    private boolean passed;
    private List<EvaluationResult> rootResults;
    private String errorMessage;

    public static PromotionScore failed(Long promotionRuleId, String errorMessage) {
        return PromotionScore.builder()
                .promotionRuleId(promotionRuleId)
                .score(0)
                .maxPossibleScore(0)
                .passed(false)
                .errorMessage(errorMessage)
                .build();
    }

    /**
     * Tính % score đạt được so với max
     * Use case: Hiển thị cho user "Bạn đã đạt 80/100 điểm của promotion này"
     */
    public double getScorePercentage() {
        return maxPossibleScore > 0 ? (score * 100.0 / maxPossibleScore) : 0;
    }
}
