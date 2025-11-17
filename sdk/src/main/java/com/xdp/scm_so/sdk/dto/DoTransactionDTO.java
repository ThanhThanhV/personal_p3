package com.xdp.scm_so.sdk.dto;

import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Giao dich xuat kho ban hang (Delivery Order)
public class DoTransactionDTO extends BaseTransactionDTO {

    Long id;

    String type;

    String code;

    // ID phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    Long doHeaderId;

    // Ma phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    String doHeaderCode;

    // Ma don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    String soHeaderCode;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    Long soHeaderId;

    // ID giao dich ban hang (Lay tu Yeu cau mua hang trong so_service.so_transaction)
    Long soTransactionId;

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

    List<InfoExchangeDTO> infoExchanges;

    public DoTransactionDTO(Long id, String code, Long doHeaderId, String doHeaderCode,
                            String soHeaderCode, Long soHeaderId, Long soTransactionId,
                            Long refId, String refCode, String refHeaderCode,
                            Long itemId, String itemCode, String itemName, Long siteId, Long warehouseId, String unit,
                            Double soQuantity, Double soQuantityDelivered, Double quantity, Double invQuantityReceived,
                            BigDecimal unitCost, BigDecimal totalAmount, String description,
                            Long companyId, Date createDate, String createBy, Date modifiedDate,
                            String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.doHeaderId = doHeaderId;
        this.doHeaderCode = doHeaderCode;
        this.soHeaderCode = soHeaderCode;
        this.soHeaderId = soHeaderId;
        this.soTransactionId = soTransactionId;
        this.refId = refId;
        this.refCode = refCode;
        this.refHeaderCode = refHeaderCode;
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.soQuantity = soQuantity;
        this.soQuantityDelivered = soQuantityDelivered;
        this.quantity = quantity;
        this.invQuantityReceived = invQuantityReceived;
        this.unitCost = unitCost;
        this.totalAmount = totalAmount;
        this.description = description;
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

}
