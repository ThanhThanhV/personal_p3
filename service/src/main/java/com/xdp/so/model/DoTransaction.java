package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.config.share.utils.Constants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Optional;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "do_transaction",
        indexes = {
                @Index(name = "do_transaction_idx_status", columnList = "companyId, status"),
                @Index(name = "do_transaction_idx_item", columnList = "companyId, itemId, itemCode"),
                @Index(name = "do_transaction_idx_site_warehouse", columnList = "companyId, warehouseId, siteId"),
                @Index(name = "do_transaction_idx_header", columnList = "companyId, headerId, headerCode"),
                @Index(name = "do_transaction_idx_ref_id", columnList = "companyId, refId"),
                @Index(name = "do_transaction_idx_ref_code", columnList = "companyId, refCode"),
                @Index(name = "do_transaction_idx_ref_header_code", columnList = "companyId, refHeaderCode"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
// Giao dich xuat kho ban hang (Delivery Order)
public class DoTransaction extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false, length = 50)
    String code;

    // ID don dat hang (Lay tu Yeu cau mua hang trong po_service.do_header)
    @Column(nullable = false)
    Long headerId;

    // Ma don dat hang (Lay tu Yeu cau mua hang trong po_service.do_header)
    @Column(length = 50)
    String headerCode;

    // ID tham chieu Giao dich
    Long refId;

    // Ma tham chieu Giao dich
    String refCode;

    // Ma tham chieu cua Phieu
    String refHeaderCode;

    // ID Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    @Column(nullable = false)
    Long itemId;

    // Ma Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemCode;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    // Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    @Column(nullable = false)
    Long siteId;

    // Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    @Column(nullable = false)
    Long warehouseId;

    // Don vi tinh
    @Column(nullable = false, length = 15)
    String unit;

    // So luong
    @Column(nullable = false)
    Double quantity;

    // Don gia
    BigDecimal unitCost;

    // Thue
    String taxCode;

    // Gia truoc thue
    BigDecimal amountBeforeTax;

    // Gia sau thue
    BigDecimal amountAfterTax;

    // Giam gia, chiet khau
    BigDecimal discount;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    BigDecimal totalTaxAmount;

    @Column(columnDefinition = "text")
    String description;

    public BigDecimal getTotalAmount() {
        BigDecimal quantity = Optional.ofNullable(this.getQuantity())
                .map(BigDecimal::valueOf)
                .orElse(BigDecimal.ZERO);

        BigDecimal unitCost = Optional.ofNullable(this.getUnitCost()).orElse(BigDecimal.ZERO);
        return quantity.multiply(unitCost);
    }

    private static DoTransaction baseBuild(RequestContext context, DoTransactionDTO dto) {
        Long id = SnowflakeId.getInstance().nextId();
        return DoTransaction.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id)))
                .refId(dto.getRefId())
                .refCode(dto.getRefCode())
                .refHeaderCode(dto.getRefHeaderCode())
                .itemId(dto.getItemId())
                .itemCode(dto.getItemCode())
                .itemName(dto.getItemName())
                .siteId(dto.getSiteId())
                .warehouseId(dto.getWarehouseId())
                .unit(dto.getUnit())
                .quantity(dto.getQuantity())
                .unitCost(dto.getUnitCost())
                .taxCode(dto.getTaxCode())
                .amountBeforeTax(dto.getAmountBeforeTax())
                .amountAfterTax(dto.getAmountAfterTax())
                .discount(dto.getDiscount())
                .totalAmount(dto.getTotalAmount())
                .totalTaxAmount(dto.getTotalTaxAmount())
                .description(dto.getDescription())
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }

    public static DoTransaction create(RequestContext context, DoTransactionDTO dto) {
        DoTransaction base = baseBuild(context, dto);
        base.setHeaderId(dto.getHeaderId());
        base.setHeaderCode(dto.getHeaderCode());
        return base;
    }

    public static DoTransaction create(RequestContext context, DoHeader header, DoTransactionDTO dto) {
        DoTransaction base = baseBuild(context, dto);
        base.setHeaderId(header.getId());
        base.setHeaderCode(header.getCode());
        return base;
    }

    public static DoTransaction createByOdoo(RequestContext context, DoHeader header, DoTransactionDTO transaction) {
        Long id = SnowflakeId.getInstance().nextId();
        return DoTransaction.builder()
                .id(id)
                .code(Optional.ofNullable(header.getCode()).orElse(String.valueOf(id)))
                .headerId(header.getId())
                .headerCode(header.getCode())
                .itemId(transaction.getItemId())
                .itemCode(transaction.getItemCode())
                .itemName(transaction.getItemName())
                .siteId(transaction.getSiteId())
                .warehouseId(transaction.getWarehouseId())
                .unit(transaction.getUnit())
                .quantity(transaction.getQuantity())
                .unitCost(transaction.getUnitCost())
                .taxCode(transaction.getTaxCode())
                .amountBeforeTax(transaction.getAmountBeforeTax())
                .amountAfterTax(transaction.getAmountAfterTax())
                .discount(transaction.getDiscount())
                .totalAmount(transaction.getTotalAmount())
                .totalTaxAmount(transaction.getTotalTaxAmount())
                // Info Audit
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(Constants.ENTITY_ACTIVE)
                .build();
    }

    /*public static DoTransactionDTO create(RequestContext context, SoTransactionDTO soTransactionDTO) {
        return DoTransactionDTO.builder()
                .refId(soTransactionDTO.getId())
                .refCode(soTransactionDTO.getCode())
                .refHeaderCode(soTransactionDTO.getHeaderCode())
                .itemId(soTransactionDTO.getItemId())
                .itemCode(soTransactionDTO.getItemCode())
                .itemName(soTransactionDTO.getItemName())
                .siteId(soTransactionDTO.getSiteId())
                .warehouseId(soTransactionDTO.getWarehouseId())
                .unit(soTransactionDTO.getUnit())
                .quantity(soTransactionDTO.getQuantity())
                .unitCost(soTransactionDTO.getUnitCost())
                .totalAmount(soTransactionDTO.getTotalAmount())
                .key(StringUtils.buildMultiKey(soTransactionDTO.getHeaderId(), soTransactionDTO.getId()))
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }*/

    public void update(RequestContext context, DoTransactionDTO dto) {
        this.setItemId(dto.getItemId());
        this.setItemCode(dto.getItemCode());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setWarehouseId(dto.getWarehouseId());
        this.setUnit(dto.getUnit());
        this.setQuantity(dto.getQuantity());
        this.setUnitCost(dto.getUnitCost());
        this.setTaxCode(dto.getTaxCode());
        this.setAmountBeforeTax(dto.getAmountBeforeTax());
        this.setAmountAfterTax(dto.getAmountAfterTax());
        this.setDiscount(dto.getDiscount());
        this.setTotalAmount(BigDecimal.valueOf(dto.getQuantity() * dto.getUnitCost().doubleValue()));
        this.setTotalTaxAmount(dto.getTotalTaxAmount());
        this.setDescription(dto.getDescription());

        // Audit
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

}