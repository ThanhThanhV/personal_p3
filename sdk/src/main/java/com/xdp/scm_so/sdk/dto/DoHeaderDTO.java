package com.xdp.scm_so.sdk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Phieu xuat kho ban hang (Delivery Order)
public class DoHeaderDTO extends XDPBaseDTO {

    String code;

    String name;

    String type;

    // Kieu ban hang
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    @Column(length = 15)
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    @Column(length = 15)
    String transType;

    String transaction;

    // Ngay giao dich
    Date transDate;

    // Ky ke toan
    String period;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So chung tu
    String documentNo;

    // Ngay chung tu
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date documentDate;

    // Loai tien te
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    Date exchangeRateEffectDate;

    // Ti gia
    Double exchangeRate;

    // Tong tien
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    // Trang thai giao hang
    String deliveryStatus;

    Map<String, Object> description;

    // Nguoi phu trach
    String responsibleId;

    Long processInstanceId;

    String state;

}
