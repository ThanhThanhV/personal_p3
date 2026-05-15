package com.xdp.scm_so.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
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
// Don ban hang
public class SoHeaderDTO extends XDPBaseDTO {

    String code;

    String name;

    String type;

    // Kieu ban hang
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    String transType;

    String transaction;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So hop dong
    String contractNo;

    // Han muc cong no
    String debtLimit;

    // Bang gia ap dung
    String applicablePrice;

    // Loai tien te
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant exchangeRateEffectDate;

    // Ti gia
    Double exchangeRate;

    // Ky han thanh toan
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant paymentDeadline;

    // Ngay giao hang
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant shippingDate;

    // Ngay huy hoa don
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant invoiceCancelDate;

    // Tong tien don ban hang (Tong cac giao dich chi tiet)
    BigDecimal totalOrderAmount;

    // Tong gia tri giam gia (Tong cac giao dich chi tiet)
    BigDecimal totalDiscountValue;

    // Tong tien = totalOrderAmount - totalDiscountValue
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    // Trang thai don hang
    String orderStatus;

    String description;

    // Nguoi phu trach
    String responsibleId;

    Long processInstanceId;

    String state;


}
