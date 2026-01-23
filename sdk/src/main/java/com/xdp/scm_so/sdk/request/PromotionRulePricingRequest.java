package com.xdp.scm_so.sdk.request;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionRulePricingRequest {
    private Long saleOrderId;
    private List<String> itemCodes;
    private Map<String,Object> data; // Dùng để lấy theo data;
    private String currency;
    private List<Long> promotionRuleIds;
}
