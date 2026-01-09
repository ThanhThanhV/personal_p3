package com.xdp.scm_so.sdk.dto;

import jakarta.persistence.Column;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionRulePricingDTO extends XDPBaseDTO {
    private Long promotionRuleId;
    private String type; // all,group,item
    private String description; // mô tả
    private String discountType; // percent|amount|fix, all + group chỉ có percent
    private BigDecimal discountValue;
    private String itemGroup; // nhóm Item nếu chọn group
    private Long itemPriceId; // ItemPrice nếu chọn item
}
