package com.xdp.so.dto;

import com.xdp.config.share.utils.Constants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.so.dto.projection.DoTransactionProjection;
import com.xdp.so.utils.MapUtils;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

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
    Long headerId;

    // Ma phieu giao hang (Phieu xuat hang) (Lay tu Yeu cau mua hang trong so_service.do_header)
    String headerCode;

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

    // So luong
    Double quantity;

    // Don gia
    BigDecimal unitCost;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    String description;

    String key;

    RemainingInfoDTO remainingInfo;

    List<InfoExchangeDTO> infoExchanges;

    public static DoTransactionDTO toDTO(DoTransactionProjection p) {
        RemainingInfoDTO remaining = RemainingInfoDTO.builder()
                .totalQuantity(p.getTotalQuantity())
                .draftQuantity(p.getDraftQuantity())
                .usedQuantity(p.getUsedQuantity())
                .otherDraftQuantity(p.getOtherDraftQuantity())
                .otherUsedQuantity(p.getOtherUsedQuantity())
                .remainingQuantity(
                        MapUtils.safe(p.getTotalQuantity())
                                - MapUtils.safe(p.getDraftQuantity())
                                - MapUtils.safe(p.getUsedQuantity())
                )
                .build();

        return DoTransactionDTO.builder()
                .id(p.getId())
                .code(p.getCode())
                .headerId(p.getHeaderId())
                .headerCode(p.getHeaderCode())
                .refId(p.getRefId())
                .refCode(p.getRefCode())
                .refHeaderCode(p.getRefHeaderCode())
                .itemId(p.getItemId())
                .itemCode(p.getItemCode())
                .itemName(p.getItemName())
                .siteId(p.getSiteId())
                .warehouseId(p.getWarehouseId())
                .unit(p.getUnit())
                .quantity(p.getQuantity())
                .unitCost(p.getUnitCost())
                .totalAmount(p.getTotalAmount())
                .description(p.getDescription())
                // Info Audit
                .companyId(p.getCompanyId())
                .createBy(p.getCreateBy())
                .createDate(p.getCreateDate())
                .updateBy(p.getUpdateBy())
                .modifiedDate(p.getModifiedDate())
                .version(p.getVersion())
                .status(p.getStatus())
                .remainingInfo(remaining)
                .build();
    }

    public DoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long refId, String refCode, String refHeaderCode,
                            Long itemId, String itemCode, String itemName, Long siteId, Long warehouseId, String unit,
                            Double quantity, BigDecimal unitCost, BigDecimal totalAmount, String description,
                            Long companyId, Date createDate, String createBy, Date modifiedDate,
                            String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.headerId = headerId;
        this.headerCode = headerCode;
        this.refId = refId;
        this.refCode = refCode;
        this.refHeaderCode = refHeaderCode;
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.totalAmount = totalAmount;
        this.description = description;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public static DoTransactionDTO create(RequestContext context, DoHeaderDTO headerDTO, DoTransactionDTO dto) {
        Long id = SnowflakeId.getInstance().nextId();
        return DoTransactionDTO.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id)))
                .headerId(headerDTO.getId())
                .headerCode(headerDTO.getCode())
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
                .totalAmount(BigDecimal.valueOf(dto.getQuantity() * dto.getUnitCost().doubleValue()))
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(Constants.ENTITY_ACTIVE)
                .isNew(true)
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
