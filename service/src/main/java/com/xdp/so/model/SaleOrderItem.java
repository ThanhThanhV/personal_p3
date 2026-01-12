package com.xdp.so.model;

import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderItem extends BaseEntity<Long> {

    @Id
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
