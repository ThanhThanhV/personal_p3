package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Giao dich don ban hang
public class SoTransactionDTO extends XDPBaseDTO {

    Long id;

    Long checkId;

    String code;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    Long headerId;

    // Ma don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    String headerCode;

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

    // Don gia
    BigDecimal unitCost;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    // Giam gia
    BigDecimal discount;

    // Thanh tien = totalAmount - discount
    BigDecimal totalAmountDiscount;

    String description;

    // ===== SAP integration fields (Ticket #19) =====
    String poItem;
    java.time.Instant firstDeliveryDate;
    java.time.Instant lastDeliveryDate;
    java.time.Instant latestShippingDate;
    String pol;
    String pod;
}
