package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import com.xdp.so.dto.projection.DoHeaderProjection;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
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

    // Nhom ban hang
    Long saleGroupId;

    // Co cau to chuc ban hang
    Long saleOrgId;

    // Kieu ban hang
    String salesStyle;

    // Loai giao dich lay tu MD transactionType lay truong Code
    @Column(length = 15)
    String transCode;

    // Loai giao dich lay tu MD transactionType lay truong Type
    @Column(length = 15)
    String transType;

    // Ngay giao dich
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant transDate;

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
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant documentDate;

    // Loai tien te
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant exchangeRateEffectDate;

    // Ti gia
    BigDecimal exchangeRate;

    // Tong tien
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    // Trang thai giao hang
    String deliveryStatus;

    String description;

    // Nguoi phu trach
    String responsibleId;

    @Builder.Default
    boolean syncAuto = false;

    @Builder.Default
    boolean odoo = false;

    @Schema(description = "Workflow Config")
    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    List<DoTransactionDTO> transactions;

    public void buildConfigWorkflow() {
        if (workflowConfig == null) {
            workflowConfig = new HashMap<>();
        }
        workflowConfig.put("refApp", ApplicationConstants.Application.SCM_SO_SERVICE.getValue());
        workflowConfig.put("refEntity", ApplicationConstants.Entity.do_header.getValue());
        workflowConfig.put("refType", ApplicationConstants.WorkflowRootType.DO.name());
        workflowConfig.put("refId", getId());
    }

    public static DoHeaderDTO toDTO(DoHeaderProjection v) {
        if (ObjectUtils.isEmpty(v)) {
            return null;
        }

        return DoHeaderDTO.builder()
                .id(v.getId())
                .code(v.getCode())
                .name(v.getName())
                .type(v.getType())
                .refCode(v.getRefCode())
                .relatedRef(v.getRelatedRef())
                .saleGroupId(v.getSaleGroupId())
                .saleOrgId(v.getSaleOrgId())
                .salesStyle(v.getSalesStyle())
                .transCode(v.getTransCode())
                .transType(v.getTransType())
                .transDate(v.getTransDate())
                .transaction(v.getTransaction())
                .period(v.getPeriod())
                .customerCode(v.getCustomerCode())
                .contractNo(v.getContractNo())
                .documentNo(v.getDocumentNo())
                .documentDate(v.getDocumentDate())
                .currency(v.getCurrency())
                .exchangeType(v.getExchangeType())
                .exchangeRateEffectDate(v.getExchangeRateEffectDate())
                .exchangeRate(v.getExchangeRate())
                .totalAmount(v.getTotalAmount())
                .requester(v.getRequester())
                .deliveryStatus(v.getDeliveryStatus())
                .responsibleId(v.getResponsibleId())
                .companyId(v.getCompanyId())
                .createDate(v.getCreateDate())
                .createBy(v.getCreateBy())
                .modifiedDate(v.getModifiedDate())
                .updateBy(v.getUpdateBy())
                .version(v.getVersion())
                .status(v.getStatus())
                .build();
    }

    public DoHeaderDTO(Long id, String code, String name, String type, String refCode, String relatedRef,
                       Long saleGroupId, Long saleOrgId, String salesStyle, String transCode, String transType,
                       Instant transDate, String transaction, String period, String customerCode, String contractNo,
                       String documentNo, Instant documentDate, String currency, String exchangeType, Instant exchangeRateEffectDate,
                       BigDecimal exchangeRate, BigDecimal totalAmount, String requester, String deliveryStatus, String responsibleId,
                       Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                       String updateBy, Long version, Integer status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.refCode = refCode;
        this.relatedRef = relatedRef;
        this.saleGroupId = saleGroupId;
        this.saleOrgId = saleOrgId;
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

        // Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public void init(RequestContext context) {
        Instant now = context.getRequestTime();

        this.setId(SnowflakeId.getInstance().nextId());

        // Audit
        this.setCreateDate(now);
        this.setCreateBy(context.getRequester());
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
        this.setStatus(ApplicationConstants.STATUS_NEW);
        this.setNew(true);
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

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
