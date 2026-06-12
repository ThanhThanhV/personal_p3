package com.xdp.so.dto;

import com.xdp.config.share.utils.Constants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.QuantitySummaryDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.projection.DoTransactionProjection;
import com.xdp.so.utils.ApplicationConstants;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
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

    Long soTransactionId;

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

    // So luong da dung tai thoi diem
    @Builder.Default
    BigDecimal usedQtyAtTime = BigDecimal.ZERO;

    // So luong con lai tai thoi diem
    @Builder.Default
    BigDecimal remainQtyAtTime = BigDecimal.ZERO;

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

    String description;

    String key;

    RemainingInfoDTO remainingInfo;

    QuantitySummaryDTO quantitySummaryDTO;

    List<InfoExchangeDTO> infoExchanges;

    public BigDecimal getTotalAmount() {
        BigDecimal quantity = Optional.ofNullable(this.getQuantity())
                .map(BigDecimal::valueOf)
                .orElse(BigDecimal.ZERO);

        BigDecimal unitCost = Optional.ofNullable(this.getUnitCost()).orElse(BigDecimal.ZERO);
        return quantity.multiply(unitCost);
    }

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
                .usedQtyAtTime(p.getUsedQtyAtTime())
                .remainQtyAtTime(p.getRemainQtyAtTime())
                .unitCost(p.getUnitCost())
                .taxCode(p.getTaxCode())
                .amountBeforeTax(p.getAmountBeforeTax())
                .amountAfterTax(p.getAmountAfterTax())
                .discount(p.getDiscount())
                .totalAmount(p.getTotalAmount())
                .totalTaxAmount(p.getTotalTaxAmount())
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
                            Double quantity, BigDecimal usedQtyAtTime, BigDecimal remainQtyAtTime,
                            BigDecimal unitCost, String taxCode, BigDecimal amountBeforeTax, BigDecimal amountAfterTax,
                            BigDecimal discount, BigDecimal totalAmount, BigDecimal totalTaxAmount, String description,
                            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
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
        this.usedQtyAtTime = usedQtyAtTime;
        this.remainQtyAtTime = remainQtyAtTime;
        this.unitCost = unitCost;
        this.taxCode = taxCode;
        this.amountBeforeTax = amountBeforeTax;
        this.amountAfterTax = amountAfterTax;
        this.discount = discount;
        this.totalAmount = totalAmount;
        this.totalTaxAmount = totalTaxAmount;
        this.description = description;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public static DoTransactionDTO create(RequestContext context, DoHeaderDTO headerDTO, DoTransactionDTO dto) {
        Instant now = context.getRequestTime();
        Long id = SnowflakeId.getInstance().nextId();
        String code = headerDTO.getCode() + ApplicationConstants.TransactionCode._DOT_.name() + id;
        return DoTransactionDTO.builder()
                .id(id)
                .code(code)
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
                .usedQtyAtTime(dto.getUsedQtyAtTime())
                .remainQtyAtTime(dto.getRemainQtyAtTime())
                .unitCost(dto.getUnitCost())
                .taxCode(dto.getTaxCode())
                .amountBeforeTax(dto.getAmountBeforeTax())
                .amountAfterTax(dto.getAmountAfterTax())
                .discount(dto.getDiscount())
                .totalAmount(dto.getTotalAmount())
                .totalTaxAmount(dto.getTotalTaxAmount())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(Constants.ENTITY_ACTIVE)
                .isNew(true)
                .build();
    }

    public void update(RequestContext context, DoTransactionDTO dto) {
        Instant now = context.getRequestTime();

        this.setItemId(dto.getItemId());
        this.setItemCode(dto.getItemCode());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setWarehouseId(dto.getWarehouseId());
        this.setUnit(dto.getUnit());
        this.setQuantity(dto.getQuantity());
        this.setUsedQtyAtTime(dto.getUsedQtyAtTime());
        this.setRemainQtyAtTime(dto.getRemainQtyAtTime());
        this.setUnitCost(dto.getUnitCost());
        this.setTaxCode(dto.getTaxCode());
        this.setAmountBeforeTax(dto.getAmountBeforeTax());
        this.setAmountAfterTax(dto.getAmountAfterTax());
        this.setDiscount(dto.getDiscount());
        this.setTotalAmount(dto.getTotalAmount());
        this.setTotalTaxAmount(dto.getTotalTaxAmount());
        this.setDescription(dto.getDescription());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
