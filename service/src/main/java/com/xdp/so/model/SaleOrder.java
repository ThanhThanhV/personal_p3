/*
package com.xdp.so.model;

// import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.workflow.sdk.model.WorkflowProcess;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.Instant;
import java.util.Map;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        indexes = {
                @Index(name = "sale_order_idx_search", columnList = "companyId, soType, code,description,status,state")
        }
)
public class SaleOrder extends PersistableEntity<Long> implements WorkflowProcess {

    @Id
    private Long id;
    private String soType;
    private String code;
    private String customerCode;
    private String customerGroup;
    private String currency;
    //    @Temporal(TemporalType.TIMESTAMP)
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
//  @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
//    private Instant exchangeDate;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> data;
    @Column(columnDefinition = "text")
    private String description;
    Long processInstanceId;
    String state;

    public static SaleOrder of(RequestContext context, String code, SaleOrderDTO dto) {
        Map<String, Object> data = dto.getData();
        if (data == null) throw new BusinessException(ApplicationConstants.ValidationCode.data_not_found);
        String customerCode = MapUtils.getString(data, "customerCode");
        String customerGroup = MapUtils.getString(data, "customerGroup");
        String currency = MapUtils.getString(data, "currency");
        String soType = MapUtils.getString(data, "soType");
        return SaleOrder.builder()
                .code(code)
                .customerCode(customerCode)
                .customerGroup(customerGroup)
                .currency(currency)
                .soType(soType)
                .data(data)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .createDate(new Instant())
                .updateBy(context.getRequester())
                .modifiedDate(new Instant())
                .status(ApplicationConstants.ENTITY_DRAFT)
                .description(dto.getDescription())
                .build();
    }

    public SaleOrderDTO toDTO() {
        return SaleOrderDTO.builder()
                .id(getId())
                .code(getCode())
                .data(getData())
                .state(getState())
                .processInstanceId(getProcessInstanceId())
                .soType(getSoType())
                .customerCode(getCustomerCode())
                .customerGroup(getCustomerGroup())
                .currency(getCurrency())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .status(getStatus())
                .build();
    }

    public void update(RequestContext context, SaleOrderDTO dto) {
        Map<String, Object> data = dto.getData();
        if (data == null) throw new BusinessException(ApplicationConstants.ValidationCode.data_not_found);
        String customerCode = MapUtils.getString(data, "customerCode");
        String customerGroup = MapUtils.getString(data, "customerGroup");
        String currency = MapUtils.getString(data, "currency");
        String soType = MapUtils.getString(data, "soType");
        this.customerCode = customerCode;
        this.customerGroup = customerGroup;
        this.currency = currency;
        this.soType = soType;
        this.data = data;
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(new Instant());
        this.description = dto.getDescription();
    }
}
*/
