package com.xdp.so.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

/**
 * 1 dòng Báo cáo doanh số theo khách hàng = 1 nhóm (Khách hàng, Mặt hàng + ĐVT, Loại tiền).
 * Tên khách hàng, mã hàng do FE resolve theo customerCode / itemId.
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Dòng Báo cáo doanh số theo khách hàng")
public class SalesByCustomerReportRow {

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "ID hàng hoá")
    Long itemId;

    @Schema(description = "Tên hàng hoá")
    String itemName;

    @Schema(description = "Đơn vị tính (mã)")
    String unit;

    @Schema(description = "Loại tiền")
    String currency;

    @Schema(description = "Số lượng")
    BigDecimal quantity;

    @Schema(description = "Doanh số nguyên tệ = tổng tiền sau thuế theo loại tiền của SO")
    BigDecimal amount;

    @Schema(description = "Doanh số quy đổi = Doanh số nguyên tệ × Tỷ giá SO")
    BigDecimal convertedAmount;
}
