package com.xdp.so.model;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.DoDeliveryInfoDTO;
import com.xdp.so.utils.ApplicationConstants;
import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Tab "Thông tin giao hàng" của DO — N dòng / 1 do_header.
 * Dòng thừa hưởng từ SO (so_delivery_info) được gom theo địa chỉ giao + kho xuất + điều kiện giao hàng.
 */
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "do_delivery_info",
        indexes = {
                @Index(name = "do_delivery_info_idx_header", columnList = "companyId, doHeaderId")
        }
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoDeliveryInfo extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long doHeaderId;

    Integer lineNo;

    @Column(length = 500)
    String deliveryCondition;

    Long warehouseId;
    @Column(length = 100)
    String warehouseCode;

    Long deliveryAddressId;
    @Column(length = 100)
    String deliveryAddressCode;

    @Column(length = 1000)
    String invoiceAddress;

    Long shippingMethodId;
    @Column(length = 100)
    String shippingMethodCode;

    /** true = thừa hưởng từ SO, false = người dùng thêm tay */
    boolean inherited;

    /** Mã các SO đã gom vào dòng này */
    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    Set<String> sourceSoCodes;

    public static DoDeliveryInfo of(RequestContext context, Long doHeaderId, DoDeliveryInfoDTO dto) {
        DoDeliveryInfo entity = DoDeliveryInfo.builder()
                .id(SnowflakeId.getInstance().nextId())
                .doHeaderId(doHeaderId)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .createDate(context.getRequestTime())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .inherited(dto.isInherited())
                .build();
        entity.update(context, dto);
        return entity;
    }

    public void update(RequestContext context, DoDeliveryInfoDTO dto) {
        this.setLineNo(dto.getLineNo());
        this.setDeliveryCondition(dto.getDeliveryCondition());
        this.setWarehouseId(dto.getWarehouseId());
        this.setWarehouseCode(dto.getWarehouseCode());
        this.setDeliveryAddressId(dto.getDeliveryAddressId());
        this.setDeliveryAddressCode(dto.getDeliveryAddressCode());
        this.setInvoiceAddress(dto.getInvoiceAddress());
        this.setShippingMethodId(dto.getShippingMethodId());
        this.setShippingMethodCode(dto.getShippingMethodCode());
        this.setSourceSoCodes(new LinkedHashSet<>(dto.getSourceSoCodes()));

        // Audit
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }

    public DoDeliveryInfoDTO toDTO() {
        return DoDeliveryInfoDTO.builder()
                .id(id)
                .doHeaderId(doHeaderId)
                .lineNo(lineNo)
                .deliveryCondition(deliveryCondition)
                .warehouseId(warehouseId)
                .warehouseCode(warehouseCode)
                .deliveryAddressId(deliveryAddressId)
                .deliveryAddressCode(deliveryAddressCode)
                .invoiceAddress(invoiceAddress)
                .shippingMethodId(shippingMethodId)
                .shippingMethodCode(shippingMethodCode)
                .inherited(inherited)
                .sourceSoCodes(sourceSoCodes == null ? new LinkedHashSet<>() : new LinkedHashSet<>(sourceSoCodes))
                .build();
    }
}
