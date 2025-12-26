package com.xdp.scm_so.sdk.dto;

import jakarta.persistence.Column;
import lombok.*;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleActionDTO {
    private Long id;
    private Long companyId;
    private Long promotionRuleId;
    private String type;
    private String discountType;
    private String BigDecimal;

    private String description;
}
