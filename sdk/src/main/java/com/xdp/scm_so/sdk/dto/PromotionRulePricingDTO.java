package com.xdp.scm_so.sdk.dto;

import com.xdp.lib.converter.HashMapConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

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
    private String itemName;
    private String currency;
    private BigDecimal price;
    private BigDecimal priceAfterDiscount;
    private Integer priority;
    private Date fromDate;
    private Date toDate;
    private Map<String, Object> configs;

    public PromotionRulePricingDTO(Long promotionRuleId, String type, String discountType, BigDecimal discountValue, String itemGroup, Long itemPriceId, Integer priority, Map<String, Object> configs) {
        this.promotionRuleId = promotionRuleId;
        this.type = type;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.itemGroup = itemGroup;
        this.itemPriceId = itemPriceId;
        this.priority = priority;
        this.configs = configs;
    }

    public PromotionRulePricingDTO(Long id, Long promotionRuleId, String type, String discountType, String description,
                                   BigDecimal discountValue, String itemGroup, Long itemPriceId, BigDecimal price,
                                   String currency, Date fromDate, Date toDate, Map<String, Object> configs,String itemCode) {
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
        this.configs = configs;
        this.itemCode = itemCode;
    }
}
