package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Điều kiện bậc thang theo số lượng hoặc số tiền")
public class RuleItemTransactionConditionDTO {

    @Schema(description = "Id", example = "2001")
    Long id;

    @Schema(
            description = "Loại đối tượng tham chiếu",
            example = "PRICE_RULE_ITEM",
            allowableValues = {
                    "PRICE_RULE_ITEM",
                    "DISCOUNT_RULE_ITEM"
            }
    )
    String refType;

    /**
     * price_rule_item.id hoặc discount_rule_item.id
     */
    @Schema(description = "Id đối tượng tham chiếu", example = "5001")
    Long refId;

    @Schema(description = "Loại điều kiện giao dịch", example = "quantity", allowableValues = {"quantity", "amount"})
    String conditionType;

    @Schema(description = "Giá trị từ", example = "1")
    BigDecimal fromValue;

    @Schema(description = "Giá trị đến. Null nghĩa là không giới hạn", example = "10", nullable = true)
    BigDecimal toValue;

    @Schema(description = "Giá trị áp dụng khi match khoảng này", example = "5")
    BigDecimal actionValue;

    @Schema(description = "Loại giá trị áp dụng", example = "PERCENT", allowableValues = {"PERCENT", "AMOUNT", "FIX_PRICE", "FIX_PRICE_VALUE"})
    String actionType;

    @Schema(description = "Độ ưu tiên", example = "0")
    Integer priority;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

    public RuleItemTransactionCondition toEntity() {
        return RuleItemTransactionCondition.builder()
                .id(id)
                .conditionType(conditionType)
                .fromValue(fromValue)
                .toValue(toValue)
                .actionValue(actionValue)
                .actionType(actionType)
                .priority(priority)
                .configs(configs)
                .refId(refId)
                .refType(refType)
                .build();
    }

    public static RuleItemTransactionConditionDTO of(
            RuleItemTransactionCondition entity
    ) {
        return RuleItemTransactionConditionDTO.builder()
                .id(entity.getId())
                .conditionType(entity.getConditionType())
                .fromValue(entity.getFromValue())
                .toValue(entity.getToValue())
                .actionValue(entity.getActionValue())
                .actionType(entity.getActionType())
                .priority(entity.getPriority())
                .configs(entity.getConfigs())
                .refId(entity.getRefId())
                .refType(entity.getRefType())
                .build();
    }

}