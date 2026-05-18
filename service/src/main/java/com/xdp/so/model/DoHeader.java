package com.xdp.so.model;

// import com.fasterxml.jackson.annotation.JsonFormat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.ODOO;
import com.xdp.workflow.sdk.model.WorkflowProcess;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "do_header",
        indexes = {
                @Index(name = "do_header_unique", columnList = "companyId, code", unique = true),
                @Index(name = "do_header_idx_trans_code", columnList = "companyId, transCode"),
                @Index(name = "do_header_idx_code", columnList = "companyId, code"),
                @Index(name = "do_header_idx_ref_code", columnList = "companyId, refCode"),
                @Index(name = "do_header_idx_transaction", columnList = "companyId, transaction"),
                @Index(name = "do_header_idx_status", columnList = "companyId, status"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
// Phieu xuat kho ban hang (Delivery Order)
public class DoHeader extends PersistableEntity<Long> implements WorkflowProcess {

    @Id
    Long id;

    @Column(nullable = false, length = 30)
    String code;

    String name;

    @Column(length = 15)
    String type;

    @Column(length = 50)
    String refCode;

    @Column(length = 50)
    String relatedRef;

    // Nhom ban hang
    Long saleGroupId;

    // Co cau to chuc ban hang
    Long saleOrgId;

    // Kieu ban hang
    @Column(length = 30)
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    @Column(length = 15)
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    @Column(length = 15)
    String transType;

    String transaction;

    // Ngay giao dich
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant transDate;

    // Ky ke toan
    @Column(nullable = false)
    String period;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So hop dong
    @Column(length = 30)
    String contractNo;

    // So chung tu
    @Column(length = 30)
    String documentNo;

    // Ngay chung tu
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant documentDate;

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

    // Tong tien
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    // Trang thai giao hang
    String deliveryStatus;

    @Column(columnDefinition = "text")
    String description;

    // Nguoi phu trach
    @Column(name = "responsible_id")
    String responsibleId;

    @Column(name = "process_instance_id")
    Long processInstanceId;

    @Column(name = "state")
    String state;

    public static DoHeader create(RequestContext context, DoHeaderDTO dto) {
        String transType = dto.getTransType().toUpperCase();
        String transaction = ObjectUtils.isNotEmpty(transType) ? transType.split("-")[0] : transType;
        Instant now = context.getRequestTime();
        Long id = SnowflakeId.getInstance().nextId();
        return DoHeader.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id))) // Tam thoi chua co tu sinh ma code
                .name(dto.getName())
                .type(dto.getType())
                .salesStyle(dto.getSalesStyle())
                .transCode(dto.getTransCode())
                .transType(transType)
                .transDate(dto.getTransDate())
                .transaction(transaction)
                .period(dto.getPeriod())
                .customerCode(dto.getCustomerCode())
                .contractNo(dto.getContractNo())
                .documentNo(dto.getDocumentNo())
                .documentDate(dto.getDocumentDate())
                .currency(dto.getCurrency())
                .exchangeType(dto.getExchangeType())
                .exchangeRateEffectDate(dto.getExchangeRateEffectDate())
                .exchangeRate(dto.getExchangeRate())
                .totalAmount(dto.getTotalAmount())
                .requester(dto.getRequester())
                .deliveryStatus(dto.getDeliveryStatus())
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
                .build();
    }

    public static DoHeader createByOdoo(RequestContext context, DoHeaderDTO dto) {
        Instant now = context.getRequestTime();
        Long id = SnowflakeId.getInstance().nextId();
        return DoHeader.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id))) // Tam thoi chua co tu sinh ma code
                .name(dto.getName())
                .type(dto.getType())
                .refCode(dto.getRefCode())
                .relatedRef(dto.getRelatedRef())
                .salesStyle(dto.getSalesStyle())
                .transCode(Optional.ofNullable(dto.getTransCode()).orElse(ODOO.VALUE_ODOO.getValue()))
                .transType(Optional.ofNullable(dto.getTransCode()).orElse(ODOO.VALUE_ODOO.getValue()))
                .transDate(dto.getTransDate())
                .transaction(ODOO.VALUE_ODOO.getValue())
                .period(dto.getPeriod())
                .customerCode(dto.getCustomerCode())
                .contractNo(dto.getContractNo())
                .documentNo(dto.getDocumentNo())
                .documentDate(dto.getDocumentDate())
                .currency(dto.getCurrency())
                .exchangeType(dto.getExchangeType())
                .exchangeRateEffectDate(dto.getExchangeRateEffectDate())
                .exchangeRate(dto.getExchangeRate())
                .totalAmount(dto.getTotalAmount())
                .requester(dto.getRequester())
                .deliveryStatus(dto.getDeliveryStatus())
                .description(dto.getDescription())
                .responsibleId(dto.getResponsibleId())
                .processInstanceId(dto.getProcessInstanceId())
                .state(dto.getState())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.STATUS_APPROVED)
                .build();
    }

    public void update(RequestContext context, DoHeaderDTO dto) {
        Instant now = context.getRequestTime();
        String transType = dto.getTransType().toUpperCase();
        String transaction = ObjectUtils.isNotEmpty(transType) ? transType.split("-")[0] : transType;

        this.setCode(dto.getCode());
        this.setName(dto.getName());
        this.setType(dto.getType());
        this.setSalesStyle(dto.getSalesStyle());
        this.setTransCode(dto.getTransCode());
        this.setTransType(transType);
        this.setTransDate(dto.getTransDate());
        this.setTransaction(transaction);
        this.setPeriod(dto.getPeriod());
        this.setCustomerCode(dto.getCustomerCode());
        this.setContractNo(dto.getContractNo());
        this.setDocumentNo(dto.getDocumentNo());
        this.setCurrency(dto.getCurrency());
        this.setExchangeType(dto.getExchangeType());
        this.setExchangeRateEffectDate(dto.getExchangeRateEffectDate());
        this.setExchangeRate(dto.getExchangeRate());
        this.setTotalAmount(dto.getTotalAmount());
        this.setRequester(dto.getRequester());
        this.setDeliveryStatus(dto.getDeliveryStatus());
        this.setDescription(dto.getDescription());
        this.setResponsibleId(dto.getResponsibleId());
        this.setProcessInstanceId(dto.getProcessInstanceId());
        this.setState(dto.getState());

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