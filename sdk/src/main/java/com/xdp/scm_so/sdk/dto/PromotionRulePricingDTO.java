package com.xdp.scm_so.sdk.dto;

import jakarta.persistence.Column;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;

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
    private Integer priority;
    private Date fromDate;
    private Date toDate;

    public PromotionRulePricingDTO(Long promotionRuleId, String type, String discountType, BigDecimal discountValue, String itemGroup, Long itemPriceId, Integer priority){
        this.promotionRuleId = promotionRuleId;
        this.type = type;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.itemGroup = itemGroup;
        this.itemPriceId = itemPriceId;
        this.priority = priority;
    }

    public PromotionRulePricingDTO(Long id, Long promotionRuleId, String type, String discountType,String  description,
                                   BigDecimal discountValue, String itemGroup, Long itemPriceId, BigDecimal price,
                                   String currency,Date fromDate,Date toDate){
        this.id = id;
        this.promotionRuleId = promotionRuleId;
        this.type = type;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.itemGroup = itemGroup;
        this.itemPriceId = itemPriceId;
        this.price = price;
        this.currency = currency;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.description = description;
    }
}
