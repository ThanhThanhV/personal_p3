package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.so.dto.RequestContext;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "so_transaction",
        indexes = {
                @Index(name = "so_transaction_idx_so_header", columnList = "companyId, soHeaderId"),
                @Index(name = "so_transaction_idx_status", columnList = "companyId, status"),
                @Index(name = "so_transaction_idx_item", columnList = "companyId, item"),
                @Index(name = "so_transaction_idx_site_warehouse", columnList = "companyId, warehouseId, siteId"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
// Giao dich don ban hang
public class SoTransaction extends PersistableEntity<Long> {

    @Id
    Long id;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    @Column(nullable = false)
    Long soHeaderId;

    // Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    @Column(nullable = false)
    Long itemId;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    // Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    @Column(nullable = false)
    Long siteId;

    // Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    @Column(nullable = false)
    Long warehouseId;

    // Don vi tinh
    @Column(nullable = false, length = 15)
    String unit;

    // So luong
    @Column(nullable = false)
    Double quantity;

    // So luong da giao
    Double quantityDelivered;

    // Don gia
    BigDecimal unitCost;

    // Tong tien = unitCost * quantity
    BigDecimal totalAmount;

    // Giam gia
    BigDecimal discount;

    // Thanh tien = totalAmount - discount
    BigDecimal totalAmountDiscount;

    @Column(columnDefinition = "text")
    String description;

    public static SoTransaction create(RequestContext context, Long soHeaderId, SoTransactionDTO dto) {
        return SoTransaction.builder()
                .id(SnowflakeId.getInstance().nextId())
                .soHeaderId(soHeaderId)
                .itemId(dto.getItemId())
                .itemName(dto.getItemName())
                .siteId(dto.getSiteId())
                .warehouseId(dto.getWarehouseId())
                .unit(dto.getUnit())
                .quantity(dto.getQuantity())
                .quantityDelivered(dto.getQuantityDelivered())
                .unitCost(dto.getUnitCost())
                .totalAmount(dto.getTotalAmount())
                .discount(dto.getDiscount())
                .totalAmountDiscount(dto.getTotalAmountDiscount())
                .description(dto.getDescription())
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }

    public void update(RequestContext context, SoTransactionDTO dto) {
        this.setItemId(dto.getItemId());
        this.setItemName(dto.getItemName());
        this.setSiteId(dto.getSiteId());
        this.setWarehouseId(dto.getWarehouseId());
        this.setUnit(dto.getUnit());
        this.setQuantity(dto.getQuantity());
        this.setUnitCost(dto.getUnitCost());
        this.setTotalAmount(dto.getTotalAmount());
        this.setDiscount(dto.getDiscount());
        this.setTotalAmountDiscount(dto.getTotalAmountDiscount());
        this.setDescription(dto.getDescription());

        // Audit
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

    public static SoTransactionDTO toDTO(SoTransaction entity) {
        return MapperUtils.map(entity, new SoTransactionDTO());
    }

    public static List<SoTransactionDTO> toDTOs(List<SoTransaction> entities) {
        return entities.stream().map(SoTransaction::toDTO).collect(Collectors.toList());
    }

}