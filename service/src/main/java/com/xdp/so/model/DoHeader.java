package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.DoHeaderDTO;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.so.dto.RequestContext;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.workflow.sdk.model.WorkflowProcess;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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

    // Kieu ban hang
    @Column(length = 30)
    String salesStyle;

    // Loai giao dich (Lay tu Category loai giao dich)
    @Column(length = 15)
    String transType;

    // Ngay giao dich
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    @Column(nullable = false)
    Date transDate;

    // Ky ke toan
    @Column(nullable = false)
    String period;

    // Ma khach hang (Lay tu MD Category Nha cung cap)
    String customerCode;

    // So chung tu
    @Column(length = 30)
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
    @Column(nullable = false)
    String currency;

    // Loai ty gia (Lay tu MD Category Loai ty gia)
    String exchangeType;

    // Ngay hieu luc ty gia
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date exchangeRateEffectDate;

    // Ti gia
    @Column(nullable = false)
    Double exchangeRate;

    // Tong tien
    BigDecimal totalAmount;

    // Nguoi yeu cau
    String requester;

    @Column(columnDefinition = "text")
    @Convert(converter = HashMapConverter.class)
    Map<String, Object> description;

    // Nguoi phu trach
    @Column(name = "responsible_id")
    String responsibleId;

    @Column(name = "process_instance_id")
    Long processInstanceId;

    @Column(name = "state")
    String state;

    public static DoHeader create(RequestContext context, DoHeaderDTO dto) {
        Long id = SnowflakeId.getInstance().nextId();
        return DoHeader.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id))) // Tam thoi chua co tu sinh ma code
                .name(dto.getName())
                .type(dto.getType())
                .salesStyle(dto.getSalesStyle())
                .transType(dto.getTransType())
                .transDate(dto.getTransDate())
                .period(dto.getPeriod())
                .customerCode(dto.getCustomerCode())
                .documentNo(dto.getDocumentNo())
                .documentDate(dto.getDocumentDate())
                .currency(dto.getCurrency())
                .exchangeType(dto.getExchangeType())
                .exchangeRateEffectDate(dto.getExchangeRateEffectDate())
                .exchangeRate(dto.getExchangeRate())
                .totalAmount(dto.getTotalAmount())
                .requester(dto.getRequester())
                .description(dto.getDescription())
                .responsibleId(dto.getResponsibleId())
                .processInstanceId(dto.getProcessInstanceId())
                .state(dto.getState())
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.STATUS_NEW)
                .build();
    }

    public void update(RequestContext context, DoHeaderDTO dto) {
        this.setCode(dto.getCode());
        this.setName(dto.getName());
        this.setType(dto.getType());
        this.setSalesStyle(dto.getSalesStyle());
        this.setTransType(dto.getTransType());
        this.setTransDate(dto.getTransDate());
        this.setPeriod(dto.getPeriod());
        this.setCustomerCode(dto.getCustomerCode());
        this.setDocumentNo(dto.getDocumentNo());
        this.setCurrency(dto.getCurrency());
        this.setExchangeType(dto.getExchangeType());
        this.setExchangeRateEffectDate(dto.getExchangeRateEffectDate());
        this.setExchangeRate(dto.getExchangeRate());
        this.setTotalAmount(dto.getTotalAmount());
        this.setRequester(dto.getRequester());
        this.setDescription(dto.getDescription());
        this.setResponsibleId(dto.getResponsibleId());
        this.setProcessInstanceId(dto.getProcessInstanceId());
        this.setState(dto.getState());

        // Audit
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

    public void changeStatus(RequestContext context, Integer status) {
        this.setStatus(status);
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

    public static DoHeaderDTO toDTO(DoHeader entity) {
        return MapperUtils.map(entity, new DoHeaderDTO());
    }

    public static List<DoHeaderDTO> toDTOs(List<DoHeader> entities) {
        return entities.stream().map(DoHeader::toDTO).collect(Collectors.toList());
    }

}