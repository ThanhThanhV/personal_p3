package com.xdp.scm_so.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    Instant documentDate;

    // So hop dong
    String contractNo;

    // Han muc cong no
    String debtLimit;

    // Bang gia ap dung
    String applicablePrice;

    // Loai tien te
    String currency;

    // ===== SAP integration fields (Ticket #19) =====
    String sapSoDoc;
    Long distributionChannelId;
    Long divisionId;
    Long saleOfficeId;
    Long brokerId;
    Long shipToId;
    String paymentMethod;
    Long paymentTermId;
    String incotermVersion;
    String incoterm;
    String pol;
    String pod;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    Instant exchangeRateEffectDate;

    // Ti gia
    BigDecimal exchangeRate;

    // Ky han thanh toan

    Instant paymentDeadline;

    // Ngay giao hang
    Instant shippingDate;

    // Ngay huy hoa don
    Instant invoiceCancelDate;

    // Tong tien truoc thue
    BigDecimal totalAmountBeforeTax;

    // Tong tien sau thue
    BigDecimal totalAmountAfterTax;

    // Nguoi yeu cau
    String requester;

    // Trang thai don hang
    String orderStatus;

    String description;

    // Nguoi phu trach
    String responsibleId;

    Map<String, Object> data;

    Map<String, Object> configs;

    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    @Builder.Default
    Map<String, Object> extData = new HashMap<>();

    @Builder.Default
    List<SoTransactionDTO> transactions = new ArrayList<>();

}
