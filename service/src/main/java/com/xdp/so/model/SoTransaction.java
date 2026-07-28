package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "so_transaction",
        indexes = {
                @Index(name = "so_transaction_idx_header", columnList = "companyId, headerId, headerCode"),
                @Index(name = "so_transaction_idx_status", columnList = "companyId, status"),
                @Index(name = "so_transaction_idx_item", columnList = "companyId, itemId"),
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

    @Column(nullable = false, length = 50)
    String code;

    // ID don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    @Column(nullable = false)
    Long headerId;

    // Ma don ban hang (Lay tu Yeu cau mua hang trong so_service.so_header)
    @Column(length = 50)
    String headerCode;

    // ID Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    @Column(name = "item_id")
    Long itemId;

    // Ten Hang hoa (Lay tu Hang hoa trong scm_inv_service.item)
    String itemName;

    // ID Nha may/Xuong (Lay tu Nha may trong scm_inv_service.site)
    @Column(name = "site_id")
    Long siteId;

    // ID Kho hang (Lay tu Kho hang trong scm_inv_service.warehouse)
    @Column(name = "warehouse_id")
    Long warehouseId;

    // ID vi tri
    @Column(name = "location_id")
    Long locationId;

    // ID so lo
    @Column(name = "lot_id")
    Long lotId;

    // Don vi tinh
    @Column(nullable = false, length = 15)
    String unit;

    // Loai thue
    String taxCode;

    // Ty gia thue
    BigDecimal taxRate;

    // So luong
    @Column(nullable = false)
    BigDecimal quantity;

    // Don gia
    BigDecimal unitCost;

    // ID quy tac gia
    Long priceRuleId;

    // Gia goc truoc khi ap price rule - dung tinh gia von cho bao cao tong hop SO
    BigDecimal originalPrice;

    // Gia ban
    BigDecimal sellingPrice;

    // ID quy tac chiet khau
    Long discountRuleId;

    // Gia tri chiet khau %
    BigDecimal discountValue;

    // Gia tri da duoc chiet khau
    BigDecimal discountAmount;

    // Gia sau cung = Gia ban (sellingPrice) - Gia tri da duoc chiet khau (discountAmount)
    BigDecimal discountPrice;

    // Tong tien truoc thue = Gia sau cung (discountPrice) * So luong (quantity)
    BigDecimal totalAmountBeforeTax;

    // Tong tien sau thue = Tong tien truoc thue (totalAmountBeforeTax) * (Ty gia) taxRate
    BigDecimal totalAmountAfterTax;

    // Tong tien = unitCost * quantity
    // BigDecimal totalAmount;

    // Thanh tien = totalAmount - discount
    // BigDecimal totalAmountDiscount;

    @Column(columnDefinition = "text")
    String description;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> data;

    // ===== SAP integration fields (Ticket #19, BA spec v0.1-8) =====
    @Column(length = 20)
    String poItem;            // 00xxxxxxxx-00xxx (PO+item linked)
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant firstDeliveryDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant lastDeliveryDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant latestShippingDate;
    @Column(length = 255)
    String pol;              // item-level Port of Loading
    @Column(length = 255)
    String pod;              // item-level Port of Discharge

    // Trạng thái đơn hàng từ SAP (BA spec mục 21). P=Pending, D=Done, C=Cancelled.
    @Column(length = 2)
    String sapStatus;
    @Column(length = 100)
    String sapStatusText;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant sapStatusSyncedAt;

}