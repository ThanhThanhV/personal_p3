package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin chi tiết mặt hàng đơn bán hàng cũ")
public class SaleOrderItemDTO {

    @Schema(description = "ID chi tiết mặt hàng")
    private Long id;

    @Schema(description = "ID công ty")
    private Long companyId;

    @Schema(description = "ID đơn bán hàng")
    private Long saleOrderId;

    @Schema(description = "Mã hàng hóa")
    private String itemCode;

    @Schema(description = "Tên hàng hóa")
    private String itemName;

    @Schema(description = "Đơn vị tính")
    private String unitItem;

    @Schema(description = "Số lượng")
    private BigDecimal quantity;

    @Schema(description = "Số tiền nguyên tệ")
    private BigDecimal originalAmount;

    @Schema(description = "Số tiền quy đổi")
    private BigDecimal localAmount;

    @Schema(description = "Tiền chiết khấu nguyên tệ")
    private BigDecimal originalDiscountAmount;

    @Schema(description = "Tiền chiết khấu quy đổi")
    private BigDecimal localDiscountAmount;

    @Schema(description = "Tiền trước thuế nguyên tệ")
    private BigDecimal originalAmountBeforeTax;

    @Schema(description = "Tiền trước thuế quy đổi")
    private BigDecimal localAmountBeforeTax;

    @Schema(description = "Tiền thuế nguyên tệ")
    private BigDecimal originalTaxAmount;

    @Schema(description = "Tiền thuế quy đổi")
    private BigDecimal localTaxAmount;

    @Schema(description = "Tiền sau thuế nguyên tệ")
    private BigDecimal originalAmountAfterTax;

    @Schema(description = "Tiền sau thuế quy đổi")
    private BigDecimal localAmountAfterTax;

    @Schema(description = "ID quy tắc khuyến mãi áp dụng")
    private Long promotionRulePricingId;

}
