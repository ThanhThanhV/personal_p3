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
// Giao dich xuat kho ban hang (Delivery Order)
public class DoTransactionDTO extends XDPBaseDTO {

    Long id;

    String type;

    String code;

    // ID phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    Long doHeaderId;

    // Ma phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    String doHeaderCode;

    // ID tham chieu Giao dich
    Long refId;

    // Ma tham chieu Giao dich
    String refCode;

    // Ma tham chieu cua Phieu
    String refHeaderCode;

    // Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    Long itemId;

    // Ma Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemCode;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    String itemAccountId;

    // Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    Long siteId;

    // Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    Long warehouseId;

    // Don vi tinh
    String unit;

    // So luong xuat trong SO
    Double soQuantity;

    // So luong da xuat cua SO
    Double soQuantityDelivered;

    // So luong
    Double quantity;

    // Don gia
    BigDecimal unitCost;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    // So luong da ghi nhan o kho
    Double invQuantityReceived;

    String description;

    String key;

}
