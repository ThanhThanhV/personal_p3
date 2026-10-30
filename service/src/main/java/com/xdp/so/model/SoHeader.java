package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.utils.ApplicationConstants;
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
public class SoHeader extends PersistableEntity<Long> {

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

    // ID khach hang CRM (dung cho credit limit check FR-013)
    Long customerId;

    Instant documentDate;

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

    // SAP SALES_ORDER trả về sau khi CREATE_SALES_ORDER thành công (Ticket #19).
    @Column(length = 20)
    String sapSoDoc;

    // ===== SAP integration fields (Ticket #19, BA spec v0.1-8) =====
    Long distributionChannelId;     // FK MDM distribution_channel
    Long divisionId;                // FK MDM division
    Long saleOfficeId;              // FK MDM sales_group type=sales-office
    Long brokerId;                  // FK CRM account (broker BP)
    Long shipToId;                  // FK CRM account (ship-to)
    @Column(length = 10) String paymentMethod;     // A/R/T/S enum (19 options)
    Long paymentTermId;             // FK MDM payment_term
    @Column(length = 10) String incotermVersion;   // "2020"
    @Column(length = 10) String incoterm;          // FOB/CIF/EXW...
    @Column(length = 255) String pol;              // Port of Loading
    @Column(length = 255) String pod;              // Port of Discharge

    // #15 Đối tác bảo hiểm — Vendor md-core (ratingCode=insurance). Tự động flow từ PAKD/Quote xuống SO.
    Long insuranceVendorId;         // -> insurance_vendor_id

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant exchangeRateEffectDate;

    // Ti gia
    @Column(nullable = false)
    BigDecimal exchangeRate;

    // Ky han thanh toan

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant paymentDeadline;

    // Ngay giao hang

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant shippingDate;

    // Ngay huy hoa don

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant invoiceCancelDate;

    // Tong tien truoc thue
    BigDecimal totalAmountBeforeTax;

    // Tong tien sau thue
    BigDecimal totalAmountAfterTax;

    // Nguoi yeu cau
    String requester;

    // Trang thai don hang
    String orderStatus;

    @Column(columnDefinition = "text")
    String description;

    // Nguoi phu trach
    @Column(name = "responsible_id")
    String responsibleId;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> data;

    // Co giu hang trong kho hay khong
    @Column(name = "is_keep_stock")
    @Builder.Default
    Boolean isKeepStock = false;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> configs;

    @Column(name = "cashflow_type_id")
    Long cashflowTypeId;

    /** Tham chiếu số hóa đơn/chứng từ (nhập text) */
    @Column(length = 255)
    String referenceDocument;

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
                .customerId(dto.getCustomerId())
                .documentDate(dto.getDocumentDate())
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
                .totalAmountBeforeTax(dto.getTotalAmountBeforeTax())
                .totalAmountAfterTax(dto.getTotalAmountAfterTax())
                .requester(dto.getRequester())
                .orderStatus(dto.getOrderStatus())
                .description(dto.getDescription())
                .responsibleId(dto.getResponsibleId())
                .companyId(context.getCompanyId())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.STATUS_NEW)
                .data(dto.getData())
                .configs(dto.getConfigs())
                .isKeepStock(Boolean.TRUE.equals(dto.getIsKeepStock()))
                // SAP integration (Ticket #19)
                .sapSoDoc(dto.getSapSoDoc())
                .distributionChannelId(dto.getDistributionChannelId())
                .divisionId(dto.getDivisionId())
                .saleOfficeId(dto.getSaleOfficeId())
                .brokerId(dto.getBrokerId())
                .shipToId(dto.getShipToId())
                .paymentMethod(dto.getPaymentMethod())
                .paymentTermId(dto.getPaymentTermId())
                .incotermVersion(dto.getIncotermVersion())
                .incoterm(dto.getIncoterm())
                .pol(dto.getPol())
                .pod(dto.getPod())
                .insuranceVendorId(dto.getInsuranceVendorId())   // #15 Đối tác bảo hiểm
                .cashflowTypeId(dto.getCashflowTypeId())
                .referenceDocument(dto.getReferenceDocument())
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
        this.setShippingDate(dto.getShippingDate());
        this.setInvoiceCancelDate(dto.getInvoiceCancelDate());
        this.setOrderStatus(dto.getOrderStatus());
        this.setRequester(dto.getRequester());
        this.setDescription(dto.getDescription());
        this.setResponsibleId(dto.getResponsibleId());
        this.setData(dto.getData());

        // SAP integration (Ticket #19)
        if (dto.getSapSoDoc() != null) this.setSapSoDoc(dto.getSapSoDoc());
        this.setDistributionChannelId(dto.getDistributionChannelId());
        this.setDivisionId(dto.getDivisionId());
        this.setSaleOfficeId(dto.getSaleOfficeId());
        this.setBrokerId(dto.getBrokerId());
        this.setShipToId(dto.getShipToId());
        this.setPaymentMethod(dto.getPaymentMethod());
        this.setPaymentTermId(dto.getPaymentTermId());
        this.setIncotermVersion(dto.getIncotermVersion());
        this.setIncoterm(dto.getIncoterm());
        this.setPol(dto.getPol());
        this.setPod(dto.getPod());
        this.setInsuranceVendorId(dto.getInsuranceVendorId());   // #15 Đối tác bảo hiểm
        this.setCashflowTypeId(dto.getCashflowTypeId());
        this.setReferenceDocument(dto.getReferenceDocument());

        this.setIsKeepStock(Boolean.TRUE.equals(dto.getIsKeepStock()));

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