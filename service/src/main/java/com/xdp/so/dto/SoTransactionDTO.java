package com.xdp.so.dto;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.projection.SoTransactionProjection;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin dòng hàng hóa của đơn bán hàng")
public class SoTransactionDTO extends BaseTransactionDTO {

    @Schema(description = "ID giao dịch")
    Long id;

    @Schema(description = "ID kiểm tra")
    Long checkId;

    @Schema(description = "Mã giao dịch")
    String code;

    @Schema(description = "ID đơn bán hàng")
    Long headerId;

    @Schema(description = "Mã đơn bán hàng")
    String headerCode;

    @Schema(description = "ID hàng hóa")
    Long itemId;

    @Schema(description = "Mã hàng hóa")
    String itemCode;

    @Schema(description = "Tên hàng hóa")
    String itemName;

    @Schema(description = "ID nhà máy/xưởng")
    Long siteId;

    @Schema(description = "ID kho hàng")
    Long warehouseId;

    @Schema(description = "Đơn vị tính", example = "PCS")
    String unit;

    @Schema(description = "Số lượng", example = "100")
    Double quantity;

    @Schema(description = "Đơn giá", example = "150000")
    BigDecimal unitCost;

    @Schema(description = "ID quy tắc giá", example = "21031997")
    Long priceRuleId;

    @Schema(description = "Giá bán", example = "180000")
    BigDecimal sellingPrice;

    @Schema(description = "ID quy tắc chiết khấu", example = "21031997")
    Long discountRuleId;

    @Schema(description = "Chiết khấu (%)", example = "10")
    BigDecimal discount;

    @Schema(description = "Giá trị chiết khấu", example = "18000")
    BigDecimal discountedPrice;

    @Schema(description = "Tổng tiền trước chiết khấu = đơn giá × số lượng")
    BigDecimal totalAmount;

    @Schema(description = "Thành tiền sau chiết khấu")
    BigDecimal totalAmountDiscount;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "Thông tin số lượng còn lại")
    RemainingInfoDTO remainingInfo;

    @Schema(description = "Dữ liệu mở rộng")
    Map<String, Object> data;

    @Schema(description = "Thông tin số lượng (giữ kho, đã xuất, còn lại...)")
    Map<String, Object> qtyInfo;

    public BigDecimal getTotalAmount() {
        BigDecimal quantity = Optional.ofNullable(this.getQuantity())
                .map(BigDecimal::valueOf)
                .orElse(BigDecimal.ZERO);

        BigDecimal unitCost = Optional.ofNullable(this.getUnitCost()).orElse(BigDecimal.ZERO);
        return quantity.multiply(unitCost);
    }

    public static SoTransactionDTO toDTO(SoTransactionProjection p) {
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

        return SoTransactionDTO.builder()
                .id(p.getId())
                .code(p.getCode())
                .headerId(p.getHeaderId())
                .headerCode(p.getHeaderCode())
                .itemId(p.getItemId())
                .itemCode(p.getItemCode())
                .itemName(p.getItemName())
                .siteId(p.getSiteId())
                .warehouseId(p.getWarehouseId())
                .unit(p.getUnit())
                .quantity(p.getQuantity())
                .unitCost(p.getUnitCost())
                .priceRuleId(p.getPriceRuleId())
                .sellingPrice(p.getSellingPrice())
                .discountRuleId(p.getDiscountRuleId())
                .discount(p.getDiscount())
                .discountedPrice(p.getDiscountedPrice())
                .totalAmountDiscount(p.getTotalAmountDiscount())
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
                .data(p.getData())
                .build();
    }

    public SoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long itemId, String itemCode, String itemName,
                            Long siteId, Long warehouseId, String unit,
                            Double quantity, Map<String, Object> data, Integer status
    ) {
        this.id = id;
        this.code = code;
        this.headerId = headerId;
        this.headerCode = headerCode;
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity;
        this.data = data;
        this.status = status;
    }

    public SoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long itemId, String itemCode, String itemName,
                            Long siteId, Long warehouseId, String unit, Double quantity, BigDecimal unitCost,
                            Long priceRuleId, BigDecimal sellingPrice, Long discountRuleId, BigDecimal discount, BigDecimal discountedPrice,
                            BigDecimal totalAmount, BigDecimal totalAmountDiscount, String description, Map<String, Object> data,
                            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                            String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.headerId = headerId;
        this.headerCode = headerCode;
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.priceRuleId = priceRuleId;
        this.sellingPrice = sellingPrice;
        this.discountRuleId = discountRuleId;
        this.discount = discount;
        this.discountedPrice = discountedPrice;
        this.totalAmount = totalAmount;
        this.totalAmountDiscount = totalAmountDiscount;
        this.description = description;
        this.data = data;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public static SoTransactionDTO create(RequestContext context, SoHeaderDTO headerDTO, SoTransactionDTO dto) {
        Instant now = context.getRequestTime();
        Long id = SnowflakeId.getInstance().nextId();
        String code = headerDTO.getCode() + ApplicationConstants.TransactionCode._SOT_.name() + id;
        return SoTransactionDTO.builder()
                .id(id)
                .code(code)
                .headerId(headerDTO.getId())
                .headerCode(headerDTO.getCode())
                .itemId(dto.getItemId())
                .itemCode(dto.getItemCode())
                .itemName(dto.getItemName())
                .siteId(dto.getSiteId())
                .warehouseId(dto.getWarehouseId())
                .unit(dto.getUnit())
                .quantity(dto.getQuantity())
                .unitCost(dto.getUnitCost())
                .priceRuleId(dto.getPriceRuleId())
                .sellingPrice(dto.getSellingPrice())
                .discountRuleId(dto.getDiscountRuleId())
                .discount(dto.getDiscount())
                .discountedPrice(dto.getDiscountedPrice())
                .totalAmount(dto.getTotalAmount())
                .totalAmountDiscount(dto.getTotalAmountDiscount())
                .description(dto.getDescription())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(Constants.ENTITY_ACTIVE)
                .data(dto.getData())
                .isNew(true)
                .build();
    }

    public void update(RequestContext context, SoTransactionDTO dto) {
        Instant now = context.getRequestTime();

        this.setItemId(dto.getItemId());
        this.setItemCode(dto.getItemCode());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setWarehouseId(dto.getWarehouseId());
        this.setUnit(dto.getUnit());
        this.setQuantity(dto.getQuantity());
        this.setUnitCost(dto.getUnitCost());
        this.setPriceRuleId(dto.getPriceRuleId());
        this.setSellingPrice(dto.getSellingPrice());
        this.setDiscountRuleId(dto.getDiscountRuleId());
        this.setDiscount(dto.getDiscount());
        this.setDiscountedPrice(dto.getDiscountedPrice());
        this.setTotalAmount(dto.getTotalAmount());
        this.setTotalAmountDiscount(dto.getTotalAmountDiscount());
        this.setDescription(dto.getDescription());
        this.setData(dto.getData());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
