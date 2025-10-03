package com.xdp.so.mapper;

import com.xdp.lib.utils.MapperUtils;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.so.dto.RequestContext;
import com.xdp.so.model.SoHeader;
import com.xdp.so.utils.ApplicationConstants;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class SoHeaderMapper {

    public static SoHeader create(RequestContext context, SoHeaderDTO dto) {
        Long id = SnowflakeId.getInstance().nextId();
        return SoHeader.builder()
                .id(id)
                .code(Optional.ofNullable(dto.getCode()).orElse(String.valueOf(id))) // Tam thoi chua co tu sinh ma code
                .name(dto.getName())
                .type(dto.getType())
                .salesStyle(dto.getSalesStyle())
                .transType(dto.getTransType())
                .customerCode(dto.getCustomerCode())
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

    public static SoHeader update(RequestContext context, SoHeader entity, SoHeaderDTO dto) {
        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setType(dto.getType());
        entity.setSalesStyle(dto.getSalesStyle());
        entity.setTransType(dto.getTransType());
        entity.setCustomerCode(dto.getCustomerCode());
        entity.setDebtLimit(dto.getDebtLimit());
        entity.setApplicablePrice(dto.getApplicablePrice());
        entity.setCurrency(dto.getCurrency());
        entity.setExchangeType(dto.getExchangeType());
        entity.setExchangeRateEffectDate(dto.getExchangeRateEffectDate());
        entity.setExchangeRate(dto.getExchangeRate());
        entity.setPaymentDeadline(dto.getPaymentDeadline());
        entity.setShippingDate(dto.getShippingDate());
        entity.setInvoiceCancelDate(dto.getInvoiceCancelDate());
        // entity.setTotalOrderAmount(dto.getTotalOrderAmount());
        // entity.setTotalDiscountValue(dto.getTotalDiscountValue());
        // entity.setTotalAmount(dto.getTotalAmount());
        entity.setRequester(dto.getRequester());
        entity.setDescription(dto.getDescription());
        entity.setResponsibleId(dto.getResponsibleId());
        entity.setProcessInstanceId(dto.getProcessInstanceId());
        entity.setState(dto.getState());

        // Audit
        entity.setModifiedDate(context.getRequestTime());
        entity.setUpdateBy(context.getRequester());

        return entity;
    }

    public static void changeStatus(RequestContext context, SoHeader entity, Integer status) {
        entity.setStatus(status);
        entity.setModifiedDate(context.getRequestTime());
        entity.setUpdateBy(context.getRequester());
    }

    public static SoHeaderDTO toDTO(SoHeader entity) {
        return MapperUtils.map(entity, new SoHeaderDTO());
    }

    public static List<SoHeaderDTO> toDTOs(List<SoHeader> entities) {
        return entities.stream().map(SoHeaderMapper::toDTO).collect(Collectors.toList());
    }

}
