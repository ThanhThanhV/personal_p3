package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Thông tin dòng hàng hóa của đơn bán hàng (SDK)")
public class SoTransactionDTO extends XDPBaseDTO {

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

    @Schema(description = "Số lượng", example = "100")
    BigDecimal quantity;

    @Schema(description = "Đơn giá", example = "150000")
    BigDecimal unitCost;

    @Schema(description = "Tổng tiền = unitCost * quantity")
    BigDecimal totalAmount;

    @Schema(description = "Giảm giá, chiết khấu")
    BigDecimal discount;

    @Schema(description = "Thành tiền sau chiết khấu")
    BigDecimal totalAmountDiscount;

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

    // chỉ có giá trị khi gọi qua
    // SharedSoTransactionAPI.searchForRefPO, các API khác của SDK này không set field này.
    @Schema(description = "SL còn phải mua (đã trừ SL bị PO khác phân bổ) — chỉ có ở searchForRefPO")
    BigDecimal remainingQuantity;

}
