package com.xdp.so.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Dòng thông tin giao hàng của lệnh xuất hàng")
public class DoDeliveryInfoDTO {

    @Schema(description = "ID dòng. Null = dòng mới")
    Long id;

    @Schema(description = "ID lệnh xuất hàng")
    Long doHeaderId;

    @Schema(description = "Thứ tự dòng")
    Integer lineNo;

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

    @Schema(description = "Dòng thừa hưởng từ SO (true) hay người dùng thêm tay (false)")
    boolean inherited;

    @Schema(description = "Danh sách mã SO đã gom vào dòng này")
    @Builder.Default
    Set<String> sourceSoCodes = new LinkedHashSet<>();

    public Set<String> getSourceSoCodes() {
        if (sourceSoCodes == null) {
            sourceSoCodes = new LinkedHashSet<>();
        }
        return sourceSoCodes;
    }

    /**
     * Khoá gom nhóm: cùng Địa chỉ giao hàng + cùng Kho xuất + cùng Điều kiện giao hàng → 1 dòng.
     */
    public String groupKey() {
        String address = deliveryAddressId != null ? String.valueOf(deliveryAddressId) : normalize(deliveryAddressCode);
        String warehouse = warehouseId != null ? String.valueOf(warehouseId) : normalize(warehouseCode);
        return String.join("#", Objects.toString(address, ""), Objects.toString(warehouse, ""),
                Objects.toString(normalize(deliveryCondition), ""));
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase();
    }

    /**
     * Chỉ thừa hưởng các trường thuộc khoá gom nhóm (địa chỉ giao, kho xuất, điều kiện giao hàng).
     * Địa chỉ xuất hoá đơn + Phương thức vận chuyển để trống cho người dùng tự nhập trên DO.
     */
    public static DoDeliveryInfoDTO fromSo(SoDeliveryInfoDTO so, String soCode) {
        DoDeliveryInfoDTO dto = DoDeliveryInfoDTO.builder()
                .deliveryCondition(so.getDeliveryCondition())
                .warehouseId(so.getWarehouseId())
                .warehouseCode(so.getWarehouseCode())
                .deliveryAddressId(so.getDeliveryAddressId())
                .deliveryAddressCode(so.getDeliveryAddressCode())
                .inherited(true)
                .build();
        dto.getSourceSoCodes().add(soCode);
        return dto;
    }
}
