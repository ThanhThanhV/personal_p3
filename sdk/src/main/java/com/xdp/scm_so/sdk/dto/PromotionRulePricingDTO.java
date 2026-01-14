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
    private String promotionRuleCode;
    private String promotionRuleName;
    private String type; // all,group,item
    private String description; // mô tả
    private String discountType; // percent|amount|fix, all + group chỉ có percent
    private BigDecimal discountValue;
    private String itemGroup; // nhóm Item nếu chọn group
    private Long itemPriceId; // ItemPrice nếu chọn item
    private String itemCode;
    private String currency;
    private BigDecimal price;
    private BigDecimal priceAfterDiscount;

    public PromotionRulePricingDTO(Long promotionRuleId,String type,String discountType,BigDecimal discountValue,String itemGroup,Long itemPriceId,String itemCode,String currency,BigDecimal price){
        this.promotionRuleId = promotionRuleId;
        this.type = type;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.itemGroup = itemGroup;
        this.itemPriceId = itemPriceId;
        this.itemCode = itemCode;
        this.currency = currency;
        this.price = price;
    }
}
