package com.xdp.so.model;

// import com.fasterxml.jackson.annotation.JsonFormat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.workflow.sdk.model.WorkflowProcess;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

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
                @Index(name = "so_header_idx_trans_code", columnList = "companyId, transCode"),
                @Index(name = "so_header_idx_code", columnList = "companyId, code"),
                @Index(name = "so_header_idx_transaction", columnList = "companyId, transaction"),
                @Index(name = "so_header_idx_status", columnList = "companyId, status"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
// Don ban hang
public class SoHeader extends PersistableEntity<Long> implements WorkflowProcess {

    @Id
    Long id;

    @Column(nullable = false, length = 30)
    String code;

    String name;

    @Column(length = 15)
    String type;

    // Nhom ban hang
    Long saleGroupId;

    // Co cau to chuc ban hang
    Long saleOrgId;

    // Kieu ban hang
    @Column(length = 255)
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    @Column(length = 15)
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    @Column(length = 15)
    String transType;

    String transaction;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So hop dong
    @Column(length = 30)
    String contractNo;

    // Han muc cong no
    @Column(length = 15)
    String debtLimit;

    // Bang gia ap dung
    @Column(length = 255)
    String applicablePrice;

    // Loai tien te
    @Column(nullable = false)
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant exchangeRateEffectDate;

    // Ti gia
    @Column(nullable = false)
    Double exchangeRate;

    // Ky han thanh toan
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant paymentDeadline;

    // Ngay giao hang
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant shippingDate;

    // Ngay huy hoa don
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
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

    @Column(columnDefinition = "text")
    String description;

    // Nguoi phu trach
    @Column(name = "responsible_id")
    String responsibleId;

    @Column(name = "process_instance_id")
    Long processInstanceId;

    @Column(name = "state")
    String state;

    // String saleGroupCode;
    ////    String saleOrgCode;
    ////    // Diem giao hang
    ////    String shippingPointCode;
    ////    // Phan khu ban hang
    ////    String divisionCode;
    ////    // Kenh phan phoi
    ////    String channelCode;
    ////    // Nhom khach hang
    ////    String customerGroupCode;
    ////    // Vung mien
    ////    String customerRegionCode;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> data;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> configs;

    public static SoHeader create(RequestContext context, SoHeaderDTO dto) {
        Instant now = context.getRequestTime();

        // String transType = dto.getTransType().toUpperCase();
        // String transaction = ObjectUtils.isNotEmpty(transType) ? transType.split("-")[0] : transType;
        Long id = SnowflakeId.getInstance().nextId();
        return SoHeader.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id))) // Tam thoi chua co tu sinh ma code
                .name(dto.getName())
                .type(dto.getType())
                .saleGroupId(dto.getSaleGroupId())
                .saleOrgId(dto.getSaleOrgId())
                .salesStyle(dto.getSalesStyle())
                .transCode(dto.getTransCode())
                // .transType(transType)
                // .transaction(transaction)
                .customerCode(dto.getCustomerCode())
                .contractNo(dto.getContractNo())
                .debtLimit(dto.getDebtLimit())
                .applicablePrice(dto.getApplicablePrice())
                .currency(dto.getCurrency())
                .exchangeType(dto.getExchangeType())
                .exchangeRateEffectDate(dto.getExchangeRateEffectDate())
                .exchangeRate(dto.getExchangeRate())
                .paymentDeadline(dto.getPaymentDeadline())
                .shippingDate(dto.getShippingDate())
                .invoiceCancelDate(dto.getInvoiceCancelDate())
                .totalOrderAmount(dto.getTotalOrderAmount())
                .totalDiscountValue(dto.getTotalDiscountValue())
                .totalAmount(dto.getTotalAmount())
                .requester(dto.getRequester())
                .orderStatus(dto.getOrderStatus())
                .description(dto.getDescription())
                .responsibleId(dto.getResponsibleId())
                .processInstanceId(dto.getProcessInstanceId())
                .state(dto.getState())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.STATUS_NEW)
                .data(dto.getData())
                .configs(dto.getConfigs())
                .build();
    }

    public void update(RequestContext context, SoHeaderDTO dto) {
        Instant now = context.getRequestTime();

        // String transType = dto.getTransType().toUpperCase();
        // String transaction = ObjectUtils.isNotEmpty(transType) ? transType.split("-")[0] : transType;

        // this.setCode(dto.getCode());
        this.setName(dto.getName());
        this.setType(dto.getType());
        this.setSaleGroupId(dto.getSaleGroupId());
        this.setSaleOrgId(dto.getSaleOrgId());
        this.setSalesStyle(dto.getSalesStyle());
        this.setTransCode(dto.getTransCode());
        this.setTransType(transType);
        this.setTransaction(transaction);
        this.setCustomerCode(dto.getCustomerCode());
        this.setContractNo(dto.getContractNo());
        this.setDebtLimit(dto.getDebtLimit());
        this.setApplicablePrice(dto.getApplicablePrice());
        this.setCurrency(dto.getCurrency());
        this.setExchangeType(dto.getExchangeType());
        this.setExchangeRateEffectDate(dto.getExchangeRateEffectDate());
        this.setExchangeRate(dto.getExchangeRate());
        this.setPaymentDeadline(dto.getPaymentDeadline());
        this.setShippingDate(dto.getShippingDate());
        this.setInvoiceCancelDate(dto.getInvoiceCancelDate());
        this.setOrderStatus(dto.getOrderStatus());
        this.setRequester(dto.getRequester());
        this.setDescription(dto.getDescription());
        this.setResponsibleId(dto.getResponsibleId());
        this.setProcessInstanceId(dto.getProcessInstanceId());
        this.setState(dto.getState());
        this.setData(dto.getData());

        // Cap nhap Data
        this.configs = MapUtils.mergeData(this.configs, dto.getConfigs());
        this.data = MapUtils.mergeData(this.data, dto.getData());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

    public void changeStatus(RequestContext context, Integer status) {
        Instant now = context.getRequestTime();

        this.setStatus(status);
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}