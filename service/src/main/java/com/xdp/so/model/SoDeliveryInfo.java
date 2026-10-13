package com.xdp.so.model;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.SoDeliveryInfoDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * Tab "Thông tin giao hàng" của SO — quan hệ 1-1 với so_header (soHeaderId unique).
 */
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "so_delivery_info",
        indexes = {
                @Index(name = "so_delivery_info_unique", columnList = "companyId, soHeaderId", unique = true)
        }
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoDeliveryInfo extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long soHeaderId;

    /** Điều kiện giao hàng (nhập text) */
    @Column(length = 500)
    String deliveryCondition;

    /** Địa điểm xuất (Xuất kho) — kho bên scm-inv-service */
    Long warehouseId;
    @Column(length = 100)
    String warehouseCode;

    /** Địa chỉ giao hàng — Danh mục địa chỉ giao hàng */
    Long deliveryAddressId;
    @Column(length = 100)
    String deliveryAddressCode;

    /** Địa chỉ xuất hoá đơn (nhập text) */
    @Column(length = 1000)
    String invoiceAddress;

    /** Phương thức vận chuyển — Danh mục phương thức vận chuyển */
    Long shippingMethodId;
    @Column(length = 100)
    String shippingMethodCode;

    public static SoDeliveryInfo of(RequestContext context, Long soHeaderId, SoDeliveryInfoDTO dto) {
        Instant now = context.getRequestTime();

        SoDeliveryInfo entity = SoDeliveryInfo.builder()
                .id(SnowflakeId.getInstance().nextId())
                .soHeaderId(soHeaderId)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .createDate(now)
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
        entity.update(context, dto);
        return entity;
    }

    public void update(RequestContext context, SoDeliveryInfoDTO dto) {
        this.setDeliveryCondition(dto.getDeliveryCondition());
        this.setWarehouseId(dto.getWarehouseId());
        this.setWarehouseCode(dto.getWarehouseCode());
        this.setDeliveryAddressId(dto.getDeliveryAddressId());
        this.setDeliveryAddressCode(dto.getDeliveryAddressCode());
        this.setInvoiceAddress(dto.getInvoiceAddress());
        this.setShippingMethodId(dto.getShippingMethodId());
        this.setShippingMethodCode(dto.getShippingMethodCode());

        // Audit
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }

    public SoDeliveryInfoDTO toDTO() {
        return SoDeliveryInfoDTO.builder()
                .id(id)
                .soHeaderId(soHeaderId)
                .deliveryCondition(deliveryCondition)
                .warehouseId(warehouseId)
                .warehouseCode(warehouseCode)
                .deliveryAddressId(deliveryAddressId)
                .deliveryAddressCode(deliveryAddressCode)
                .invoiceAddress(invoiceAddress)
                .shippingMethodId(shippingMethodId)
                .shippingMethodCode(shippingMethodCode)
                .build();
    }
}
