package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Thông tin dòng hàng hóa của lệnh giao hàng (SDK)")
public class DoTransactionDTO extends XDPBaseDTO {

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

    @Schema(description = "Số lượng còn lại DO → GI, theo đơn vị DO")
    RemainingInfoDTO remainingInfo;

}
