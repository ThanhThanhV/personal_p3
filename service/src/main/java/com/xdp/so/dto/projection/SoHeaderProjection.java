package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.time.Instant;

public interface SoHeaderProjection extends BaseInfo {

    Long getId();
    String getCode();
    String getName();
    String getType();

    Long getSaleGroupId();
    Long getSaleOrgId();

    String getSalesStyle();
    String getTransCode();
    String getTransType();
    String getTransaction();

    String getCustomerCode();
    String getContractNo();

    String getDebtLimit();
    String getApplicablePrice();

    String getCurrency();
    String getExchangeType();
    Instant getExchangeRateEffectDate();
    Double getExchangeRate();

    Instant getPaymentDeadline();
    Instant getShippingDate();
    Instant getInvoiceCancelDate();

    BigDecimal getTotalOrderAmount();
    BigDecimal getTotalDiscountValue();
    BigDecimal getTotalAmount();

    String getRequester();
    String getOrderStatus();

    Long getResponsibleId();
    // String getProcessInstanceId();
    // String getState();

}
