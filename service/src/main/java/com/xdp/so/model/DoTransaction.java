package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.StringUtils;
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
                @Index(name = "do_transaction_idx_do_header", columnList = "companyId, doHeaderId"),
                @Index(name = "do_transaction_idx_so_header", columnList = "companyId, soHeaderCode, soHeaderId, soTransactionId"),
                @Index(name = "do_transaction_idx_status", columnList = "companyId, status"),
                @Index(name = "do_transaction_idx_item", columnList = "companyId, itemId, itemCode"),
                @Index(name = "do_transaction_idx_site_warehouse", columnList = "companyId, warehouseId, siteId"),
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

    // ID phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    @Column(nullable = false)
    Long doHeaderId;

    // Code don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    @Column(nullable = false)
    String soHeaderCode;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    @Column(nullable = false)
    Long soHeaderId;

    // ID giao dich ban hang (Lay tu Yeu cau mua hang trong so_service.so_transaction)
    @Column(nullable = false)
    Long soTransactionId;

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

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    // So luong da ghi nhan o kho
    Double invQuantityReceived;

    @Column(columnDefinition = "text")
    String description;

    private static DoTransaction baseBuild(RequestContext context, DoTransactionDTO dto) {
        Long id = SnowflakeId.getInstance().nextId();
        return DoTransaction.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id)))
                .soHeaderId(dto.getSoHeaderId())
                .soTransactionId(dto.getSoTransactionId())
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
                .totalAmount(dto.getTotalAmount())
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
        base.setDoHeaderId(dto.getDoHeaderId());
        base.setSoHeaderCode(dto.getSoHeaderCode());
        return base;
    }

    public static DoTransaction create(RequestContext context, DoHeader header, DoTransactionDTO dto) {
        DoTransaction base = baseBuild(context, dto);
        base.setDoHeaderId(header.getId());
        base.setSoHeaderCode(dto.getSoHeaderCode());
        return base;
    }

    public static DoTransactionDTO create(RequestContext context, SoTransactionDTO soTransactionDTO) {
        return DoTransactionDTO.builder()
                .soHeaderId(soTransactionDTO.getSoHeaderId())
                .soHeaderCode(soTransactionDTO.getSoHeaderCode())
                .soTransactionId(soTransactionDTO.getId())
                .refId(soTransactionDTO.getId())
                .refCode(soTransactionDTO.getCode())
                .refHeaderCode(soTransactionDTO.getSoHeaderCode())
                .itemId(soTransactionDTO.getItemId())
                .itemCode(soTransactionDTO.getItemCode())
                .itemName(soTransactionDTO.getItemName())
                .siteId(soTransactionDTO.getSiteId())
                .warehouseId(soTransactionDTO.getWarehouseId())
                .unit(soTransactionDTO.getUnit())
                .quantity(soTransactionDTO.getQuantity())
                .unitCost(soTransactionDTO.getUnitCost())
                .totalAmount(soTransactionDTO.getTotalAmount())
                .key(StringUtils.buildMultiKey(soTransactionDTO.getSoHeaderId(), soTransactionDTO.getId()))
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }

    public void update(RequestContext context, DoTransactionDTO dto) {
        this.setItemId(dto.getItemId());
        this.setItemCode(dto.getItemCode());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setWarehouseId(dto.getWarehouseId());
        this.setUnit(dto.getUnit());
        this.setQuantity(dto.getQuantity());
        this.setUnitCost(dto.getUnitCost());
        this.setTotalAmount(BigDecimal.valueOf(dto.getQuantity() * dto.getUnitCost().doubleValue()));
        this.setDescription(dto.getDescription());

        // Audit
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

}