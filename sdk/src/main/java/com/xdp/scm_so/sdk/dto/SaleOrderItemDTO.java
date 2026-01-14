package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderItemDTO {
    private Long id;
    private Long companyId;
    private Long saleOrderId;
    private String itemCode;
    private String itemName;
    private String unitItem;
    private BigDecimal quantity;
    private BigDecimal originalAmount;
    private BigDecimal localAmount;
    private BigDecimal originalDiscountAmount;
    private BigDecimal localDiscountAmount;
    private BigDecimal originalAmountBeforeTax;
    private BigDecimal localAmountBeforeTax;
    private BigDecimal originalTaxAmount;
    private BigDecimal localTaxAmount;
    private BigDecimal originalAmountAfterTax;
    private BigDecimal localAmountAfterTax;
    private Long promotionRulePricingId;
}
