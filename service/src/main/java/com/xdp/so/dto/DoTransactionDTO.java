package com.xdp.so.dto;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.QuantitySummaryDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.projection.DoTransactionProjection;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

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
@Schema(description = "Thông tin dòng hàng hóa của lệnh giao hàng")
public class DoTransactionDTO extends BaseTransactionDTO {

    @Schema(description = "ID giao dịch")
    Long id;

    @Schema(description = "Loại giao dịch")
    String type;

    @Schema(description = "Mã giao dịch")
    String code;

    @Schema(description = "ID lệnh giao hàng")
    Long headerId;

    @Schema(description = "Mã lệnh giao hàng")
    String headerCode;

    @Schema(description = "ID tham chiếu giao dịch")
    Long refId;

    @Schema(description = "Mã tham chiếu giao dịch")
    String refCode;

    @Schema(description = "Mã tham chiếu của phiếu")
    String refHeaderCode;

    @Schema(description = "ID giao dịch đơn bán hàng liên kết")
    Long soTransactionId;

    @Schema(description = "ID hàng hóa")
    Long itemId;

    @Schema(description = "Mã hàng hóa")
    String itemCode;

    @Schema(description = "Tên hàng hóa")
    String itemName;

    @Schema(description = "ID tài khoản hàng hóa")
    String itemAccountId;

    @Schema(description = "ID nhà máy/xưởng")
    Long siteId;

    @Schema(description = "Mã nhà máy/xưởng")
    String siteCode;

    @Schema(description = "Tên nhà máy/xưởng")
    String siteName;

    @Schema(description = "ID kho hàng")
    Long warehouseId;

    @Schema(description = "Mã kho hàng")
    String warehouseCode;

    @Schema(description = "Tên kho hàng")
    String warehouseName;

    @Schema(description = "ID vị trí")
    Long locationId;

    @Schema(description = "Mã vị trí")
    String locationCode;

    @Schema(description = "Tên vị trí")
    String locationName;

    @Schema(description = "ID số lô")
    Long lotId;

    @Schema(description = "Mã số lô")
    String lotCode;

    @Schema(description = "Tên số lô")
    String lotName;

    @Schema(description = "Đơn vị tính", example = "PCS")
    String unit;

    @Schema(description = "Số lượng", example = "100")
    BigDecimal quantity;

    @Schema(description = "Số lượng đã dùng tại thời điểm")
    @Builder.Default
    BigDecimal usedQtyAtTime = BigDecimal.ZERO;

    @Schema(description = "Số lượng còn lại tại thời điểm")
    @Builder.Default
    BigDecimal remainQtyAtTime = BigDecimal.ZERO;

    @Schema(description = "Đơn giá", example = "150000")
    BigDecimal unitCost;

    @Schema(description = "Mã loại thuế áp dụng")
    String taxCode;

    @Schema(description = "Giá trị trước thuế")
    BigDecimal amountBeforeTax;

    @Schema(description = "Giá trị sau thuế")
    BigDecimal amountAfterTax;

    @Schema(description = "Giảm giá, chiết khấu")
    BigDecimal discount;

    @Schema(description = "Tổng tiền = unitCost * quantity")
    BigDecimal totalAmount;

    @Schema(description = "Tổng tiền thuế")
    BigDecimal totalTaxAmount;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "Khóa định danh dòng")
    String key;

    @Schema(description = "Snapshot số lượng theo đơn vị DO. Ở list-by/for-inv: totalQuantity=quantity gốc, "
            + "usedQuantity lấy từ ref_usage DO–INV-GI, draftQuantity=0; remainingQuantity=total-used. "
            + "GI phải kiểm thêm phiếu nháp/chờ và tồn hiện hành trước xuất.",
            schemaResolution = Schema.SchemaResolution.ALL_OF_REF)
    RemainingInfoDTO remainingInfo;

    @Schema(description = "Thông tin tóm tắt số lượng")
    QuantitySummaryDTO quantitySummaryDTO;

    @Schema(description = "Danh sách thông tin trao đổi")
    List<InfoExchangeDTO> infoExchanges;

    @Schema(description = "Có giữ hàng trong kho không")
    @Builder.Default
    Boolean isKeepStock = false;

    public BigDecimal getTotalAmount() {
        BigDecimal quantity = Optional.ofNullable(this.getQuantity())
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
                                .subtract(MapUtils.safe(p.getDraftQuantity()))
                                .subtract(MapUtils.safe(p.getUsedQuantity()))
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
                .siteCode(p.getSiteCode())
                .siteName(p.getSiteName())
                .warehouseId(p.getWarehouseId())
                .warehouseCode(p.getWarehouseCode())
                .warehouseName(p.getWarehouseName())
                .locationId(p.getLocationId())
                .locationCode(p.getLocationCode())
                .locationName(p.getLocationName())
                .lotId(p.getLotId())
                .lotCode(p.getLotCode())
                .lotName(p.getLotName())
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
                .companyId(p.getCompanyId())
                .createBy(p.getCreateBy())
                .createDate(p.getCreateDate())
                .updateBy(p.getUpdateBy())
                .modifiedDate(p.getModifiedDate())
                .version(p.getVersion())
                .status(p.getStatus())
                .remainingInfo(remaining)
                .isKeepStock(Boolean.TRUE.equals(p.getIsKeepStock()))
                .build();
    }

    public DoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long refId, String refCode, String refHeaderCode,
                            Long itemId, String itemName, Long siteId, Long warehouseId, String unit,
                            BigDecimal quantity, BigDecimal usedQtyAtTime, BigDecimal remainQtyAtTime,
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

    public DoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long refId, String refCode, String refHeaderCode,
                            Long itemId, String itemName, Long siteId, Long warehouseId, String unit,
                            BigDecimal quantity, BigDecimal usedQtyAtTime, BigDecimal remainQtyAtTime,
                            BigDecimal unitCost, String taxCode, BigDecimal amountBeforeTax, BigDecimal amountAfterTax,
                            BigDecimal discount, BigDecimal totalAmount, BigDecimal totalTaxAmount, String description,
                            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                            String updateBy, Long version, Integer status, Long locationId) {
        this(id, code, headerId, headerCode, refId, refCode, refHeaderCode,
                itemId, itemName, siteId, warehouseId, unit, quantity, usedQtyAtTime, remainQtyAtTime,
                unitCost, taxCode, amountBeforeTax, amountAfterTax, discount, totalAmount, totalTaxAmount,
                description, companyId, createDate, createBy, modifiedDate, updateBy, version, status);
        this.locationId = locationId;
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
                .siteCode(dto.getSiteCode())
                .siteName(dto.getSiteName())
                .warehouseId(dto.getWarehouseId())
                .warehouseCode(dto.getWarehouseCode())
                .warehouseName(dto.getWarehouseName())
                .locationId(dto.getLocationId())
                .locationCode(dto.getLocationCode())
                .locationName(dto.getLocationName())
                .lotId(dto.getLotId())
                .lotCode(dto.getLotCode())
                .lotName(dto.getLotName())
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
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .isNew(true)
                .isKeepStock(Boolean.TRUE.equals(dto.getIsKeepStock()))
                .build();
    }

    public void update(RequestContext context, DoTransactionDTO dto) {
        Instant now = context.getRequestTime();

        if (dto.getItemId() != null) this.setItemId(dto.getItemId());
        if (ObjectUtils.isNotEmpty(dto.getItemCode())) this.setItemCode(dto.getItemCode());
        if (ObjectUtils.isNotEmpty(dto.getItemName())) this.setItemName(dto.getItemName());
        if (dto.getSiteId() != null) this.setSiteId(dto.getSiteId());
        if (ObjectUtils.isNotEmpty(dto.getSiteCode())) this.setSiteCode(dto.getSiteCode());
        if (dto.getWarehouseId() != null) this.setWarehouseId(dto.getWarehouseId());
        if (ObjectUtils.isNotEmpty(dto.getWarehouseCode())) this.setWarehouseCode(dto.getWarehouseCode());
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
        if (dto.getIsKeepStock() != null) this.setIsKeepStock(dto.getIsKeepStock());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
