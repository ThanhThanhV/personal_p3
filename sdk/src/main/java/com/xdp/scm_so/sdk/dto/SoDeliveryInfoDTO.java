package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin giao hàng của đơn bán hàng (SDK)")
public class SoDeliveryInfoDTO {

    @Schema(description = "ID bản ghi thông tin giao hàng")
    Long id;

    @Schema(description = "ID đơn bán hàng")
    Long soHeaderId;

    @Schema(description = "Điều kiện giao hàng")
    String deliveryCondition;

    @Schema(description = "ID kho xuất (Địa điểm xuất)")
    Long warehouseId;

    @Schema(description = "Mã kho xuất (Địa điểm xuất)")
    String warehouseCode;

    @Schema(description = "ID địa chỉ giao hàng (Danh mục địa chỉ giao hàng)")
    Long deliveryAddressId;

    @Schema(description = "Mã địa chỉ giao hàng (Danh mục địa chỉ giao hàng)")
    String deliveryAddressCode;

    @Schema(description = "Địa chỉ xuất hoá đơn")
    String invoiceAddress;

    @Schema(description = "ID phương thức vận chuyển (Danh mục phương thức vận chuyển)")
    Long shippingMethodId;

    @Schema(description = "Mã phương thức vận chuyển (Danh mục phương thức vận chuyển)")
    String shippingMethodCode;
}
