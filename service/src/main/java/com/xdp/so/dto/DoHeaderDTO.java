package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import jakarta.persistence.Column;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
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

    String refCode;

    String relatedRef;

    // Kieu ban hang
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    @Column(length = 15)
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    @Column(length = 15)
    String transType;

    // Ngay giao dich
    Date transDate;

    String transaction;

    // Ky ke toan
    String period;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So hop dong
    String contractNo;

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

    boolean syncAuto;

    boolean odoo;

    List<DoTransactionDTO> transactions;

    public DoHeaderDTO(Long id, String code, String name, String type, String refCode, String relatedRef, String salesStyle, String transCode, String transType,
                       Date transDate, String transaction, String period, String customerCode, String contractNo,
                       String documentNo, Date documentDate, String currency, String exchangeType, Date exchangeRateEffectDate,
                       Double exchangeRate, BigDecimal totalAmount, String requester, String deliveryStatus,
                       String responsibleId, Long processInstanceId, String state,
                       Long companyId, Date createDate, String createBy, Date modifiedDate,
                       String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.refCode = refCode;
        this.relatedRef = relatedRef;
        this.salesStyle = salesStyle;
        this.transCode = transCode;
        this.transType = transType;
        this.transDate = transDate;
        this.transaction = transaction;
        this.period = period;
        this.customerCode = customerCode;
        this.contractNo = contractNo;
        this.documentNo = documentNo;
        this.documentDate = documentDate;
        this.currency = currency;
        this.exchangeType = exchangeType;
        this.exchangeRateEffectDate = exchangeRateEffectDate;
        this.exchangeRate = exchangeRate;
        this.totalAmount = totalAmount;
        this.requester = requester;
        this.deliveryStatus = deliveryStatus;
        this.responsibleId = responsibleId;
        this.processInstanceId = processInstanceId;
        this.state = state;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

}
