package com.xdp.scm_so.sdk.request;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionRulePricingRequest {
    private Long promotionRuleId;
    private List<ItemDTO> items;
    private String currency;
}
