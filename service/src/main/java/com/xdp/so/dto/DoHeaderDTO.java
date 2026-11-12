package com.xdp.so.dto;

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
@Schema(description = "Thông tin chung lệnh giao hàng (Service)")
public class DoHeaderDTO extends XDPBaseDTO {

    @Schema(description = "Mã lệnh giao hàng")
    String code;

    @Schema(description = "Tên lệnh giao hàng")
    String name;

    @Schema(description = "Loại lệnh giao hàng")
    String type;

    @Schema(description = "Mã chứng từ tham chiếu")
    String refCode;

    @Schema(description = "Chứng từ liên quan")
    String relatedRef;

    @Schema(description = "ID nhóm bán hàng")
    Long saleGroupId;

    @Schema(description = "ID cơ cấu tổ chức bán hàng")
    Long saleOrgId;

    @Schema(description = "Kiểu bán hàng")
    String salesStyle;

    @Column(length = 15)
    @Schema(description = "Mã loại giao dịch")
    String transCode;

    @Column(length = 15)
    @Schema(description = "Loại giao dịch")
    String transType;

    @Schema(description = "Ngày giao dịch")
    Instant transDate;

    @Schema(description = "Nghiệp vụ giao dịch")
    String transaction;

    @Schema(description = "Kỳ kế toán")
    String period;

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "Số hợp đồng")
    String contractNo;

    @Schema(description = "Số chứng từ")
    String documentNo;

    @Schema(description = "Ngày chứng từ")
    Instant documentDate;

    @Schema(description = "Loại tiền tệ")
    String currency;

    @Schema(description = "Loại tỷ giá")
    String exchangeType;

    @Schema(description = "Ngày hiệu lực tỷ giá")
    Instant exchangeRateEffectDate;

    @Schema(description = "Tỷ giá")
    BigDecimal exchangeRate;

    @Schema(description = "Tổng số tiền")
    BigDecimal totalAmount;

    @Schema(description = "Người yêu cầu")
    String requester;

    @Schema(description = "Trạng thái giao hàng")
    String deliveryStatus;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "ID người phụ trách")
    String responsibleId;

    @Schema(description = "Có giữ hàng trong kho hay không")
    @Builder.Default
    Boolean isKeepStock = false;

    @Builder.Default
    @Schema(description = "Cấu hình tự động đồng bộ")
    boolean syncAuto = false;

    @Builder.Default
    @Schema(description = "Chứng từ từ Odoo")
    boolean odoo = false;

    @Schema(description = "Cấu hình quy trình phê duyệt")
    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    @Schema(description = "Danh sách dòng hàng hóa chi tiết")
    List<DoTransactionDTO> transactions;

    @Schema(description = "Tab Thông tin giao hàng (bảng do_delivery_info). Null khi lưu = giữ nguyên dòng cũ")
    List<DoDeliveryInfoDTO> deliveryInfos;

    @Schema(description = "Phương tiện & Lái xe (bảng do_transport_info). Null khi lưu = giữ nguyên dữ liệu cũ")
    DoTransportInfoDTO transportInfo;

    @Schema(description = "Danh sách mã hóa đơn bán hàng liên kết")
    List<String> invoiceCodes;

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
                .isKeepStock(v.getIsKeepStock())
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
        this(id, code, name, type, refCode, relatedRef, saleGroupId, saleOrgId, salesStyle, transCode, transType,
                transDate, transaction, period, customerCode, contractNo, documentNo, documentDate, currency, exchangeType,
                exchangeRateEffectDate, exchangeRate, totalAmount, requester, deliveryStatus, responsibleId, false,
                companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public DoHeaderDTO(Long id, String code, String name, String type, String refCode, String relatedRef,
                       Long saleGroupId, Long saleOrgId, String salesStyle, String transCode, String transType,
                       Instant transDate, String transaction, String period, String customerCode, String contractNo,
                       String documentNo, Instant documentDate, String currency, String exchangeType, Instant exchangeRateEffectDate,
                       BigDecimal exchangeRate, BigDecimal totalAmount, String requester, String deliveryStatus, String responsibleId,
                       Boolean isKeepStock,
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
        this.setIsKeepStock(Boolean.TRUE.equals(dto.getIsKeepStock()));

        // Audit
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

}
