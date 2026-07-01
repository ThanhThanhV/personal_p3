package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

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

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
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
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant exchangeRateEffectDate;

    // Ti gia
    BigDecimal exchangeRate;

    // Ky han thanh toan
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant paymentDeadline;

    // Ngay giao hang
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant shippingDate;

    // Ngay huy hoa don
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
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

    @Schema(description = "Workflow Config")
    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    @Builder.Default
    Map<String, Object> extData = new HashMap<>();

    @Builder.Default
    List<SoTransactionDTO> transactions = new ArrayList<>();

    public void buildConfigWorkflow() {
        if (workflowConfig == null) {
            workflowConfig = new HashMap<>();
        }
        workflowConfig.put("refApp", ApplicationConstants.Application.SCM_SO_SERVICE.getValue());
        workflowConfig.put("refEntity", ApplicationConstants.Entity.so_header.getValue());
        workflowConfig.put("refType", ApplicationConstants.WorkflowRootType.SO.name());
        workflowConfig.put("refId", getId());
    }

    public Map<String, Object> getConfigs() {
        if (ObjectUtils.isEmpty(configs)) {
            configs = new HashMap<>();
            configs.put("policy", ApplicationConstants.AllocationPolicy.AUTO.getValue());
        }
        return configs;
    }

    public Map<String, Object> getExtData() {
        if (extData == null) {
            extData = new HashMap<>();
        }
        return extData;
    }

    public SoHeaderDTO(Long id, String code, String name, String type, String transaction, String customerCode,
                       Instant documentDate, String contractNo, String currency, Instant shippingDate, String requester, Integer status) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.transaction = transaction;
        this.customerCode = customerCode;
        this.documentDate = documentDate;
        this.contractNo = contractNo;
        this.currency = currency;
        this.shippingDate = shippingDate;
        this.requester = requester;
        this.status = status;
    }

    public SoHeaderDTO(Long id, String code, String name, String type, Long saleGroupId, Long saleOrgId,
                       String salesStyle, String transCode, String transType, String transaction, String customerCode,
                       Instant documentDate, String contractNo, String debtLimit, String applicablePrice, String currency,
                       String exchangeType, Instant exchangeRateEffectDate, BigDecimal exchangeRate, Instant paymentDeadline,
                       Instant shippingDate, Instant invoiceCancelDate,
                       BigDecimal totalAmountBeforeTax, BigDecimal totalAmountAfterTax,
                       String requester, String orderStatus, String responsibleId,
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
        this.documentDate = documentDate;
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
        this.totalAmountBeforeTax = totalAmountBeforeTax;
        this.totalAmountAfterTax = totalAmountAfterTax;
        this.requester = requester;
        this.orderStatus = orderStatus;
        this.responsibleId = responsibleId;
        this.data = data;
        this.configs = configs;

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

    public void update(RequestContext context, SoHeaderDTO dto) {
        Instant now = context.getRequestTime();

        this.setName(dto.getName());
        this.setType(dto.getType());
        this.setSaleGroupId(dto.getSaleGroupId());
        this.setSaleOrgId(dto.getSaleOrgId());
        this.setSalesStyle(dto.getSalesStyle());
        this.setTransCode(dto.getTransCode());
        this.setTransType(transType);
        this.setTransaction(transaction);
        this.setCustomerCode(dto.getCustomerCode());
        this.setDocumentDate(dto.getDocumentDate());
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
        this.setData(dto.getData());

        // Cap nhap Data
        this.configs = MapUtils.mergeData(this.configs, dto.getConfigs());
        this.data = MapUtils.mergeData(this.data, dto.getData());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
