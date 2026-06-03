package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.time.Instant;

public interface DoHeaderProjection extends BaseInfo {

    Long getId();
    String getCode();
    String getName();
    String getType();

    String getRefCode();
    String getRelatedRef();

    Long getSaleGroupId();
    Long getSaleOrgId();

    String getSalesStyle();
    String getTransCode();
    String getTransType();
    Instant getTransDate();
    String getTransaction();
    String getPeriod();
    String getCustomerCode();
    String getContractNo();
    String getDocumentNo();
    Instant getDocumentDate();
    String getCurrency();
    String getExchangeType();
    Instant getExchangeRateEffectDate();
    Double getExchangeRate();
    BigDecimal getTotalAmount();
    String getRequester();
    String getDeliveryStatus();

    String getResponsibleId();
    // Long getProcessInstanceId();
    // String getState();

}
