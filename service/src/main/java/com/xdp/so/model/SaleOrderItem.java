/*
package com.xdp.so.model;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.dto.SaleOrderItemDTO;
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
    private String warehouseCode;
    private String siteCode;
    //    private String itemName;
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

    public static SaleOrderItem of(RequestContext context, SaleOrderItemDTO dto) {
        return SaleOrderItem.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .saleOrderId(dto.getSaleOrderId())
                .itemCode(dto.getItemCode())
                .unitItem(dto.getUnitItem())
                .quantity(dto.getQuantity())
                .originalAmount(dto.getOriginalAmount())
                .localAmount(dto.getLocalAmount())
                .originalDiscountAmount(dto.getOriginalDiscountAmount())
                .localDiscountAmount(dto.getLocalDiscountAmount())
                .originalAmountBeforeTax(dto.getOriginalAmountBeforeTax())
                .localAmountBeforeTax(dto.getLocalAmountBeforeTax())
                .originalTaxAmount(dto.getOriginalTaxAmount())
                .localTaxAmount(dto.getLocalTaxAmount())
                .originalAmountAfterTax(dto.getOriginalAmountAfterTax())
                .localAmountAfterTax(dto.getLocalAmountAfterTax())
                .promotionRulePricingId(dto.getPromotionRulePricingId())
                .build();
    }

    public SaleOrderItemDTO toDTO(){
        return SaleOrderItemDTO.builder()
                .id(getId())
                .companyId(getCompanyId())
                .saleOrderId(getSaleOrderId())
                .itemCode(getItemCode())
                .unitItem(getUnitItem())
                .quantity(getQuantity())
                .originalAmount(getOriginalAmount())
                .localAmount(getLocalAmount())
                .originalDiscountAmount(getOriginalDiscountAmount())
                .localDiscountAmount(getLocalDiscountAmount())
                .originalAmountBeforeTax(getOriginalAmountBeforeTax())
                .localAmountBeforeTax(getLocalAmountBeforeTax())
                .originalTaxAmount(getOriginalTaxAmount())
                .localTaxAmount(getLocalTaxAmount())
                .originalAmountAfterTax(getOriginalAmountAfterTax())
                .localAmountAfterTax(getLocalAmountAfterTax())
                .promotionRulePricingId(getPromotionRulePricingId())
                .build();
    }
}
*/
