package com.xdp.so.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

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

    // Nhom ban hang
    Long saleGroupId;

    // Co cau to chuc ban hang
    Long saleOrgId;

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

    // List<SoTransactionDTO> soTransactionDTOs;

    Map<String, Object> data;

    Map<String, Object> configs;

    @Builder.Default
    List<SoTransactionDTO> transactions = new ArrayList<>();

    public Map<String, Object> getConfigs() {
        if (ObjectUtils.isEmpty(configs)) {
            configs = new HashMap<>();
            configs.put("policy", ApplicationConstants.AllocationPolicy.AUTO.getValue());
        }
        return configs;
    }

    public SoHeaderDTO(Long id, String code, String name, String transaction, String customerCode,
                       String contractNo, String currency, Instant shippingDate, String requester, Integer status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.transaction = transaction;
        this.customerCode = customerCode;
        this.contractNo = contractNo;
        this.currency = currency;
        this.shippingDate = shippingDate;
        this.requester = requester;
        this.status = status;
    }

    public SoHeaderDTO(Long id, String code, String name, String type, Long saleGroupId, Long saleOrgId,
                       String salesStyle, String transCode, String transType, String transaction, String customerCode,
                       String contractNo, String debtLimit, String applicablePrice, String currency,
                       String exchangeType, Instant exchangeRateEffectDate, Double exchangeRate, Instant paymentDeadline,
                       Instant shippingDate, Instant invoiceCancelDate, BigDecimal totalOrderAmount, BigDecimal totalDiscountValue,
                       BigDecimal totalAmount, String requester, String orderStatus,
                       String responsibleId, Long processInstanceId, String state,
                       Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                       String updateBy, Long version, Integer status, Map<String, Object> data, Map<String, Object> configs) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.saleGroupId = saleGroupId;
        this.saleOrgId = saleOrgId;
        this.salesStyle = salesStyle;
        this.transCode = transCode;
        this.transType = transType;
        this.transaction = transaction;
        this.customerCode = customerCode;
        this.contractNo = contractNo;
        this.debtLimit = debtLimit;
        this.applicablePrice = applicablePrice;
        this.currency = currency;
        this.exchangeType = exchangeType;
        this.exchangeRateEffectDate = exchangeRateEffectDate;
        this.exchangeRate = exchangeRate;
        this.paymentDeadline = paymentDeadline;
        this.shippingDate = shippingDate;
        this.invoiceCancelDate = invoiceCancelDate;
        this.totalOrderAmount = totalOrderAmount;
        this.totalDiscountValue = totalDiscountValue;
        this.totalAmount = totalAmount;
        this.requester = requester;
        this.orderStatus = orderStatus;
        this.responsibleId = responsibleId;
        this.processInstanceId = processInstanceId;
        this.state = state;
        this.data = data;
        this.configs = configs;

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

}
