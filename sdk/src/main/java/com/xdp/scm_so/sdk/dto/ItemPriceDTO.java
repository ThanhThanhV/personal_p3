package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin bảng giá sản phẩm")
public class ItemPriceDTO {

    @Schema(description = "ID bảng giá")
    private Long id;

    @Schema(description = "Mã hàng hóa")
    private String itemCode;

    @Schema(description = "Tên hàng hóa")
    private String itemName;

    @Schema(description = "Loại tiền tệ")
    private String currency;

    @Schema(description = "Giá bán")
    private BigDecimal price;

    @Schema(description = "Loại bảng giá")
    private String type;

    @Schema(description = "Ngày hiệu lực từ ngày")
    private Instant fromDate;

    @Schema(description = "Ngày hiệu lực đến ngày")
    private Instant toDate;

    @Schema(description = "Ngày tạo")
    private Instant createDate;

    @Schema(description = "Ngày cập nhật")
    private Instant modifiedDate;

    @Schema(description = "Phiên bản dữ liệu")
    private Long version;

    @Schema(description = "Trạng thái bảng giá")
    private Integer status;

    @Schema(description = "ID công ty")
    private Long companyId;

    @Schema(description = "Người tạo")
    private String createBy;

    @Schema(description = "Người cập nhật")
    private String updateBy;

    @Schema(description = "Danh sách quy tắc khuyến mãi đi kèm")
    private List<PromotionRulePricingDTO> promotionRules;

    private ItemPriceDTO(Long id, String itemCode, String currency, BigDecimal price, Instant fromDate, Instant toDate) {
        this.id = id;
        this.itemCode = itemCode;
        this.currency = currency;
        this.price = price;
        this.toDate = toDate;
        this.fromDate = fromDate;
    }

}
