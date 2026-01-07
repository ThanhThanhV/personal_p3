package com.xdp.condition.sdk.dto;

import jakarta.persistence.Column;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class RuleActionDTO extends XDPBaseDTO{
    private Long promotionRuleId;
    private String type; // all,group,item
    private String description;
    private String discountType;
    private BigDecimal discountValue;
    private String itemGroup;
    private Long ItemPriceId;
}
