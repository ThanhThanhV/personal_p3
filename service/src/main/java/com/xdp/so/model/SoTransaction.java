package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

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
// Giao dich don dat hang
public class SoTransaction extends PersistableEntity<Long> {

    @Id
    Long id;

    // ID don mua hang (Lay tu Yeu cau mua hang trong so_service.so_header)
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

}