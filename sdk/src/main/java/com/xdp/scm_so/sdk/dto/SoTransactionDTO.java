package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Giao dich don ban hang
public class SoTransactionDTO extends XDPBaseDTO {

    Long checkId;

    String code;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    Long soHeaderId;

    String soHeaderCode;

    // ID Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    Long itemId;

    // Ma Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemCode;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    // Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    Long siteId;

    // Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    Long warehouseId;

    // Don vi tinh
    String unit;

    // So luong
    Double quantity;

    // So luong da giao
    Double quantityDelivered;

    // Don gia
    BigDecimal unitCost;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    // Giam gia
    BigDecimal discount;

    // Thanh tien = totalAmount - discount
    BigDecimal totalAmountDiscount;

    String description;

    public SoTransactionDTO(Long id, String code, Long soHeaderId, String soHeaderCode, Long itemId, String itemCode, String itemName,
                            Long siteId, Long warehouseId, String unit, Double quantity, Double quantityDelivered, BigDecimal unitCost,
                            BigDecimal totalAmount, BigDecimal discount, BigDecimal totalAmountDiscount, String description,
                            Long companyId, Date createDate, String createBy, Date modifiedDate,
                            String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.soHeaderId = soHeaderId;
        this.soHeaderCode = soHeaderCode;
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity;
        this.quantityDelivered = quantityDelivered;
        this.unitCost = unitCost;
        this.totalAmount = totalAmount;
        this.discount = discount;
        this.totalAmountDiscount = totalAmountDiscount;
        this.description = description;
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

}
