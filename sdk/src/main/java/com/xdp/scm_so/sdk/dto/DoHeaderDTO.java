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
@Schema(description = "Thông tin chung lệnh giao hàng (SDK)")
public class DoHeaderDTO extends XDPBaseDTO {

    @Schema(description = "Có giữ hàng trong kho hay không")
    @Builder.Default
    Boolean isKeepStock = false;

    @Schema(description = "Mã lệnh giao hàng")
    String code;

    @Schema(description = "Tên lệnh giao hàng")
    String name;

    @Schema(description = "Loại lệnh giao hàng")
    String type;

    @Schema(description = "Kiểu bán hàng")
    String salesStyle;

    @Schema(description = "Mã loại giao dịch")
    String transCode;

    @Schema(description = "Loại giao dịch")
    String transType;

    @Schema(description = "Nghiệp vụ giao dịch")
    String transaction;

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "Số hợp đồng")
    String contractNo;

    @Schema(description = "Hạn mức công nợ")
    String debtLimit;

    @Schema(description = "Bảng giá áp dụng")
    String applicablePrice;

    @Schema(description = "Loại tiền tệ")
    String currency;

    @Schema(description = "Loại tỷ giá")
    String exchangeType;

    @Schema(description = "Ngày hiệu lực tỷ giá")
    Instant exchangeRateEffectDate;

    @Schema(description = "Tỷ giá")
    BigDecimal exchangeRate;

    @Schema(description = "Hạn thanh toán")
    Instant paymentDeadline;

    @Schema(description = "Ngày giao hàng")
    Instant shippingDate;

    @Schema(description = "Ngày hủy hóa đơn")
    Instant invoiceCancelDate;

    @Schema(description = "Tổng giá trị đơn hàng")
    BigDecimal totalOrderAmount;

    @Schema(description = "Tổng chiết khấu, giảm giá")
    BigDecimal totalDiscountValue;

    @Schema(description = "Tổng tiền thanh toán")
    BigDecimal totalAmount;

    @Schema(description = "Người yêu cầu")
    String requester;

    @Schema(description = "Trạng thái đơn hàng")
    String orderStatus;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "ID người phụ trách")
    String responsibleId;

}
