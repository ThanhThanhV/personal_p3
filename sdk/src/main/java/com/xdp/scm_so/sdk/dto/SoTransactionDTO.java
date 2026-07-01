package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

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

    // Ma Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemCode;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    // Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    String siteCode;

    // Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    String warehouseCode;

    // Don vi tinh
    String unit;

    // So luong
    BigDecimal quantity;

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
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
    String pol;
    String pod;
}
