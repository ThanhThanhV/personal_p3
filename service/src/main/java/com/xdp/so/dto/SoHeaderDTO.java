package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
@Schema(description = "Thông tin chung đơn bán hàng (Service)")
public class SoHeaderDTO extends XDPBaseDTO {

    @Schema(description = "Mã đơn bán hàng")
    String code;

    @Schema(description = "Tên đơn bán hàng")
    String name;

    @Schema(description = "Loại đơn bán hàng")
    String type;

    @Schema(description = "ID nhóm bán hàng")
    Long saleGroupId;

    @Schema(description = "ID cơ cấu tổ chức bán hàng")
    Long saleOrgId;

    @Schema(description = "Kiểu bán hàng")
    String salesStyle;

    @Schema(description = "Mã loại giao dịch")
    String transCode;

    @Schema(description = "Loại giao dịch")
    String transType;

    @Schema(description = "Nghiệp vụ giao dịch")
    String transaction;

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "ID khách hàng CRM")
    Long customerId;

    @Schema(description = "Ngày chứng từ")
    Instant documentDate;

    @Schema(description = "Số hợp đồng")
    String contractNo;

    @Schema(description = "Hạn mức công nợ")
    String debtLimit;

    @Schema(description = "Bảng giá áp dụng")
    String applicablePrice;

    @Schema(description = "Loại tiền tệ")
    String currency;

    @Schema(description = "Mã chứng từ SAP SO")
    String sapSoDoc;

    @Schema(description = "ID kênh phân phối")
    Long distributionChannelId;

    @Schema(description = "ID bộ phận bán hàng")
    Long divisionId;

    @Schema(description = "ID văn phòng bán hàng")
    Long saleOfficeId;

    @Schema(description = "ID người môi giới")
    Long brokerId;

    @Schema(description = "ID địa điểm giao hàng")
    Long shipToId;

    @Schema(description = "Phương thức thanh toán")
    String paymentMethod;

    @Schema(description = "ID điều khoản thanh toán")
    Long paymentTermId;

    @Schema(description = "Phiên bản Incoterm")
    String incotermVersion;

    @Schema(description = "Điều khoản Incoterm")
    String incoterm;

    @Schema(description = "Cảng xếp hàng (POL)")
    String pol;

    @Schema(description = "Cảng dỡ hàng (POD)")
    String pod;

    @Schema(description = "ID Đối tác bảo hiểm (Vendor md-core, ratingCode=insurance) — flow từ PAKD/Quote")
    Long insuranceVendorId;

    @Schema(description = "Loại tỷ giá")
    String exchangeType;

    @Schema(description = "Ngày hiệu lực tỷ giá")
    Instant exchangeRateEffectDate;

    @Schema(description = "Tỷ giá")
    BigDecimal exchangeRate;

    @Schema(description = "Hạn thanh toán")
    Instant paymentDeadline;

    @Schema(description = "Ngày giao hàng")
    Instant shippingDate;

    @Schema(description = "Ngày hủy hóa đơn")
    Instant invoiceCancelDate;

    @Schema(description = "Tổng tiền trước thuế")
    BigDecimal totalAmountBeforeTax;

    @Schema(description = "Tổng tiền sau thuế")
    BigDecimal totalAmountAfterTax;

    @Schema(description = "Người yêu cầu")
    String requester;

    @Schema(description = "Trạng thái đơn hàng")
    String orderStatus;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "ID người phụ trách")
    String responsibleId;

    @Schema(description = "Dữ liệu mở rộng")
    Map<String, Object> data;

    @Schema(description = "Cấu hình cấu trúc")
    Map<String, Object> configs;

    @Schema(description = "Cấu hình quy trình phê duyệt")
    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    @Schema(description = "Dữ liệu mở rộng khác")
    @Builder.Default
    Map<String, Object> extData = new HashMap<>();

    @Schema(description = "Danh sách dòng hàng hóa chi tiết")
    @Builder.Default
    List<SoTransactionDTO> transactions = new ArrayList<>();

    @Schema(description = "Tab Thông tin giao hàng (bảng so_delivery_info). Null khi lưu = giữ nguyên dữ liệu cũ")
    SoDeliveryInfoDTO deliveryInfo;

        @Schema(description = "Có giữ hàng trong kho hay không")
    @Builder.Default
    Boolean isKeepStock = false;

    @Schema(description = "ID loại dòng tiền", example = "1")
    Long cashflowTypeId;

    @Schema(description = "Tham chiếu số hóa đơn/chứng từ")
    String referenceDocument;

    @Schema(description = "Hệ thống nguồn tạo đơn (VD: CRM)")
    String sourceSystem;

    /** Cờ nội bộ đã được xác thực bởi server ERP, không deserialize từ JSON của caller */
    @JsonIgnore
    @Builder.Default
    boolean trustedCrmSource = false;

    public boolean isTrustedCrmSource() {
        return trustedCrmSource;
    }

    public void setTrustedCrmSource(boolean trustedCrmSource) {
        this.trustedCrmSource = trustedCrmSource;
    }

    public boolean claimsCrmSource() {
        if ("CRM".equalsIgnoreCase(sourceSystem)) {
            return true;
        }
        if (data != null && "CRM".equalsIgnoreCase(String.valueOf(data.get("sourceSystem")))) {
            return true;
        }
        if (extData != null && "CRM".equalsIgnoreCase(String.valueOf(extData.get("sourceSystem")))) {
            return true;
        }
        return false;
    }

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
        this(id, code, name, type, saleGroupId, saleOrgId, salesStyle, transCode, transType, transaction, customerCode,
                documentDate, contractNo, debtLimit, applicablePrice, currency, exchangeType, exchangeRateEffectDate,
                exchangeRate, paymentDeadline, shippingDate, invoiceCancelDate, totalAmountBeforeTax, totalAmountAfterTax,
                requester, orderStatus, responsibleId, companyId, createDate, createBy, modifiedDate, updateBy, version,
                status, data, configs, null, null, null, null);
    }

    public SoHeaderDTO(Long id, String code, String name, String type, Long saleGroupId, Long saleOrgId,
                       String salesStyle, String transCode, String transType, String transaction, String customerCode,
                       Instant documentDate, String contractNo, String debtLimit, String applicablePrice, String currency,
                       String exchangeType, Instant exchangeRateEffectDate, BigDecimal exchangeRate, Instant paymentDeadline,
                       Instant shippingDate, Instant invoiceCancelDate,
                       BigDecimal totalAmountBeforeTax, BigDecimal totalAmountAfterTax,
                       String requester, String orderStatus, String responsibleId,
                       Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                       String updateBy, Long version, Integer status, Map<String, Object> data, Map<String, Object> configs,
                       Long cashflowTypeId, String paymentMethod, Long paymentTermId, String referenceDocument) {
        this(id, code, name, type, saleGroupId, saleOrgId, salesStyle, transCode, transType, transaction, customerCode,
                documentDate, contractNo, debtLimit, applicablePrice, currency, exchangeType, exchangeRateEffectDate,
                exchangeRate, paymentDeadline, shippingDate, invoiceCancelDate, totalAmountBeforeTax, totalAmountAfterTax,
                requester, orderStatus, responsibleId, companyId, createDate, createBy, modifiedDate, updateBy, version,
                status, data, configs, cashflowTypeId, paymentMethod, paymentTermId, referenceDocument, false);
    }

    public SoHeaderDTO(Long id, String code, String name, String type, Long saleGroupId, Long saleOrgId,
                       String salesStyle, String transCode, String transType, String transaction, String customerCode,
                       Instant documentDate, String contractNo, String debtLimit, String applicablePrice, String currency,
                       String exchangeType, Instant exchangeRateEffectDate, BigDecimal exchangeRate, Instant paymentDeadline,
                       Instant shippingDate, Instant invoiceCancelDate,
                       BigDecimal totalAmountBeforeTax, BigDecimal totalAmountAfterTax,
                       String requester, String orderStatus, String responsibleId,
                       Long companyId, Instant createDate, String createBy, Instant modifiedDate,
                       String updateBy, Long version, Integer status, Map<String, Object> data, Map<String, Object> configs,
                       Long cashflowTypeId, String paymentMethod, Long paymentTermId, String referenceDocument, Boolean isKeepStock) {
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
        this.cashflowTypeId = cashflowTypeId;
        this.paymentMethod = paymentMethod;
        this.paymentTermId = paymentTermId;
        this.referenceDocument = referenceDocument;
        this.isKeepStock = isKeepStock;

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
        this.setCustomerId(dto.getCustomerId());
        this.setDocumentDate(dto.getDocumentDate());
        this.setContractNo(dto.getContractNo());
        this.setDebtLimit(dto.getDebtLimit());
        this.setApplicablePrice(dto.getApplicablePrice());
        this.setCurrency(dto.getCurrency());
        this.setExchangeType(dto.getExchangeType());
        this.setExchangeRateEffectDate(dto.getExchangeRateEffectDate());
        this.setExchangeRate(dto.getExchangeRate());
        this.setPaymentDeadline(dto.getPaymentDeadline());
        this.setPaymentMethod(dto.getPaymentMethod());
        this.setPaymentTermId(dto.getPaymentTermId());
        this.setReferenceDocument(dto.getReferenceDocument());
        this.setShippingDate(dto.getShippingDate());
        this.setInvoiceCancelDate(dto.getInvoiceCancelDate());
        this.setOrderStatus(dto.getOrderStatus());
        this.setRequester(dto.getRequester());
        this.setDescription(dto.getDescription());
        this.setResponsibleId(dto.getResponsibleId());
        this.setData(dto.getData());
        this.setCashflowTypeId(dto.getCashflowTypeId());
        this.setIsKeepStock(Boolean.TRUE.equals(dto.getIsKeepStock()));

        // Cap nhap Data
        this.configs = MapUtils.mergeData(this.configs, dto.getConfigs());
        this.data = MapUtils.mergeData(this.data, dto.getData());

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
