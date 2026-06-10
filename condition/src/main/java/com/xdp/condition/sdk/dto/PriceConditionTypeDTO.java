package com.xdp.condition.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceConditionTypeDTO {
    private Long id;
    private String code;
    private String name;
    private String appType;        // BASE_PRICE/DISCOUNT/SURCHARGE/FREIGHT/COST/MARKUP/TAX
    private String calcType;       // FIXED_AMOUNT/PERCENTAGE/FLAT_VALUE/FORMULA/TIERED
    private String operator;       // ADD/SUBTRACT
    private String side;           // SALES/PURCHASING/BOTH
    private String currency;       // nullable
    private String sourceType;     // MANUAL/FROM_LIST/INTEGRATION/AUTO
    private String dmnRef;
    private String formulaExpr;
    private String accountKey;
    private Boolean isStatistical;
    private Long parentId;
    private String description;
    private Instant validFrom;
    private Instant validTo;
    private String lifecycleStatus; // DRAFT/ACTIVE/INACTIVE/EXPIRED
    private Integer status;
}
