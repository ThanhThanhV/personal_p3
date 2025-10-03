package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.workflow.sdk.model.WorkflowProcess;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "so_header",
        indexes = {
                @Index(name = "so_header_unique", columnList = "companyId, code", unique = true),
                @Index(name = "so_header_idx_status", columnList = "companyId, status"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
// Don mua hang
public class SoHeader extends PersistableEntity<Long> implements WorkflowProcess {

    @Id
    Long id;

    @Column(nullable = false, length = 30)
    String code;

    String name;

    @Column(length = 15)
    String type;

    // Kieu ban hang
    @Column(length = 30)
    String salesStyle;

    // Loai giao dich (Lay tu Category loai giao dich)
    @Column(length = 15)
    String transType;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // Han muc cong no
    @Column(length = 15)
    String debtLimit;

    // Bang gia ap dung
    @Column(length = 15)
    String applicablePrice;

    // Loai tien te
    @Column(nullable = false)
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date exchangeRateEffectDate;

    // Ti gia
    @Column(nullable = false)
    Double exchangeRate;

    // Ky han thanh toan
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date paymentDeadline;

    // Ngay giao hang
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date shippingDate;

    // Ngay huy hoa don
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date invoiceCancelDate;

    // Tong tien don ban hang (Tong cac giao dich chi tiet)
    BigDecimal totalOrderAmount;

    // Tong gia tri giam gia (Tong cac giao dich chi tiet)
    BigDecimal totalDiscountValue;

    // Tong tien = totalOrderAmount - totalDiscountValue
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    @Column(columnDefinition = "text")
    @Convert(converter = HashMapConverter.class)
    Map<String, Object> description;

    // Nguoi phu trach
    @Column(name = "responsible_id")
    String responsibleId;

    @Column(name = "process_instance_id")
    Long processInstanceId;

    @Column(name = "state")
    String state;

}