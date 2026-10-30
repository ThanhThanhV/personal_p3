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

    @Schema(description = "Mã loại thuế áp dụng cho hàng hóa")
    String taxCode;

    @Schema(description = "Tỷ lệ thuế (%)", example = "10")
    BigDecimal taxRate;

    @Schema(description = "Số lượng", example = "100")
    BigDecimal quantity;

    @Schema(description = "Đơn giá", example = "150000")
    BigDecimal unitCost;

    @Schema(description = "ID quy tắc giá", example = "21031997")
    Long priceRuleId;

    @Schema(description = "Giá gốc trước khi áp quy tắc giá — dùng tính giá vốn cho báo cáo tổng hợp SO", example = "47460")
    BigDecimal originalPrice;

    @Schema(description = "Giá bán", example = "180000")
    BigDecimal sellingPrice;

    @Schema(description = "ID quy tắc chiết khấu", example = "21031997")
    Long discountRuleId;

    @Schema(description = "Giá trị chiết khấu (%)", example = "5")
    BigDecimal discountValue;

    @Schema(description = "Số tiền được chiết khấu", example = "50000")
    BigDecimal discountAmount;

    @Schema(description = "Đơn giá sau chiết khấu = Giá bán - Số tiền chiết khấu", example = "950000")
    BigDecimal discountPrice;

    @Schema(description = "Tổng tiền trước thuế = Đơn giá sau chiết khấu × Số lượng", example = "1900000")
    BigDecimal totalAmountBeforeTax;

    @Schema(description = "Tổng tiền sau thuế = Tổng tiền trước thuế + Tiền thuế", example = "2090000")
    BigDecimal totalAmountAfterTax;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "Mã PO liên kết (10+5 chars)")
    String poItem;

    @Schema(description = "Ngày giao đầu tiên")
    Instant firstDeliveryDate;

    @Schema(description = "Ngày giao cuối cùng")
    Instant lastDeliveryDate;

    @Schema(description = "Ngày ship cuối cùng")
    Instant latestShippingDate;

    @Schema(description = "Cảng đi (item-level)")
    String pol;

    @Schema(description = "Cảng đến (item-level)")
    String pod;

    @Schema(description = "Thông tin số lượng còn lại")
    RemainingInfoDTO remainingInfo;

    @Schema(description = "Dữ liệu mở rộng")
    Map<String, Object> data;

    @Schema(description = "Chính sách giữ hàng của SO (AUTO/NONE)")
    String soPolicy;

    @Schema(description = "Có giữ hàng trong kho hay không")
    Boolean isKeepStock;

    @Schema(description = "Có giữ hàng trong kho hay không (từ SO gốc)")
    Boolean soIsKeepStock;

    @Schema(description = "Thông tin số lượng (giữ kho, đã xuất, còn lại...)")
    Map<String, Object> qtyInfo;

    @Schema(description = "Dữ liệu mở rộng theo module (Stavian...) — kênh riêng, không dùng chung với 'data'")
    Map<String, Object> extData;

    public Map<String, Object> getExtData() {
        if (extData == null) {
            extData = new java.util.HashMap<>();
        }
        return extData;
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
                                .subtract(MapUtils.safe(p.getDraftQuantity()))
                                .subtract(MapUtils.safe(p.getUsedQuantity()))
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
                .taxCode(p.getTaxCode())
                .taxRate(p.getTaxRate())
                .quantity(p.getQuantity())
                .unitCost(p.getUnitCost())
                .priceRuleId(p.getPriceRuleId())
                .sellingPrice(p.getSellingPrice())
                .discountRuleId(p.getDiscountRuleId())
                .discountValue(p.getDiscountValue())
                .discountAmount(p.getDiscountAmount())
                .discountPrice(p.getDiscountPrice())
                .totalAmountBeforeTax(p.getTotalAmountBeforeTax())
                .totalAmountAfterTax(p.getTotalAmountAfterTax())
                .description(p.getDescription())
                .soPolicy(p.getSoPolicy())
                .isKeepStock(p.getIsKeepStock())
                .soIsKeepStock(p.getIsKeepStock())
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
                            Long itemId, String itemName,
                            Long siteId, Long warehouseId, String unit,
                            BigDecimal quantity, Map<String, Object> data, Integer status
    ) {
        this.id = id;
        this.code = code;
        this.headerId = headerId;
        this.headerCode = headerCode;
        this.itemId = itemId;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity;
        this.data = data;
        this.status = status;
    }

    public SoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long itemId, String itemName,
                            Long siteId, Long warehouseId, String unit, String taxCode, BigDecimal taxRate,
                            BigDecimal quantity, BigDecimal unitCost,
                            Long priceRuleId, BigDecimal originalPrice, BigDecimal sellingPrice, Long discountRuleId,
                            BigDecimal discountValue, BigDecimal discountAmount, BigDecimal discountPrice,
                            BigDecimal totalAmountBeforeTax, BigDecimal totalAmountAfterTax,
                            String description, Map<String, Object> data,
                            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                            String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.headerId = headerId;
        this.headerCode = headerCode;
        this.itemId = itemId;
        this.itemName = itemName;
        this.siteId = siteId;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.taxCode = taxCode;
        this.taxRate = taxRate;
        this.quantity = quantity;
        this.unitCost = unitCost;
        this.priceRuleId = priceRuleId;
        this.originalPrice = originalPrice;
        this.sellingPrice = sellingPrice;
        this.discountRuleId = discountRuleId;
        this.discountValue = discountValue;
        this.discountAmount = discountAmount;
        this.discountPrice = discountPrice;
        this.totalAmountBeforeTax = totalAmountBeforeTax;
        this.totalAmountAfterTax = totalAmountAfterTax;
        this.description = description;
        this.data = data;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public SoTransactionDTO(Long id, String code, Long headerId, String headerCode,
                            Long itemId, String itemName,
                            Long siteId, Long warehouseId, Long locationId, String unit, String taxCode, BigDecimal taxRate,
                            BigDecimal quantity, BigDecimal unitCost,
                            Long priceRuleId, BigDecimal originalPrice, BigDecimal sellingPrice, Long discountRuleId,
                            BigDecimal discountValue, BigDecimal discountAmount, BigDecimal discountPrice,
                            BigDecimal totalAmountBeforeTax, BigDecimal totalAmountAfterTax,
                            String description, Map<String, Object> data,
                            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                            String updateBy, Long version, Integer status) {
        this(id, code, headerId, headerCode, itemId, itemName, siteId, warehouseId, unit, taxCode, taxRate,
                quantity, unitCost, priceRuleId, originalPrice, sellingPrice, discountRuleId, discountValue,
                discountAmount, discountPrice, totalAmountBeforeTax, totalAmountAfterTax, description, data,
                companyId, createDate, createBy, modifiedDate, updateBy, version, status);
        this.locationId = locationId;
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
                .taxCode(dto.getTaxCode())
                .taxRate(dto.getTaxRate())
                .quantity(dto.getQuantity())
                .unitCost(dto.getUnitCost())
                .priceRuleId(dto.getPriceRuleId())
                .originalPrice(dto.getOriginalPrice())
                .sellingPrice(dto.getSellingPrice())
                .discountRuleId(dto.getDiscountRuleId())
                .discountValue(dto.getDiscountValue())
                .discountAmount(dto.getDiscountAmount())
                .discountPrice(dto.getDiscountPrice())
                .totalAmountBeforeTax(dto.getTotalAmountBeforeTax())
                .totalAmountAfterTax(dto.getTotalAmountAfterTax())
                .description(dto.getDescription())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(Constants.ENTITY_ACTIVE)
                .data(dto.getData())
                .extData(dto.getExtData())
                .isNew(true)
                .build();
    }

    public void update(RequestContext context, SoTransactionDTO dto) {
        Instant now = context.getRequestTime();

        this.setItemId(dto.getItemId());
        this.setItemCode(dto.getItemCode());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setSiteCode(dto.getSiteCode());
        this.setWarehouseId(dto.getWarehouseId());
        this.setWarehouseCode(dto.getWarehouseCode());
        this.setUnit(dto.getUnit());
        this.setTaxCode(dto.getTaxCode());
        this.setTaxRate(dto.getTaxRate());
        this.setQuantity(dto.getQuantity());
        this.setUnitCost(dto.getUnitCost());
        this.setPriceRuleId(dto.getPriceRuleId());
        this.setOriginalPrice(dto.getOriginalPrice());
        this.setSellingPrice(dto.getSellingPrice());
        this.setDiscountRuleId(dto.getDiscountRuleId());
        this.setDiscountValue(dto.getDiscountValue());
        this.setDiscountAmount(dto.getDiscountAmount());
        this.setDiscountPrice(dto.getDiscountPrice());
        this.setTotalAmountBeforeTax(dto.getTotalAmountBeforeTax());
        this.setTotalAmountAfterTax(dto.getTotalAmountAfterTax());
        this.setDescription(dto.getDescription());
        this.setData(dto.getData());
        this.setExtData(dto.getExtData());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
