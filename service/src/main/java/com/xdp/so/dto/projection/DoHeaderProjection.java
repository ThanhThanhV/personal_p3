package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.util.Date;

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
    Date getTransDate();
    String getTransaction();
    String getPeriod();
    String getCustomerCode();
    String getContractNo();
    String getDocumentNo();
    Date getDocumentDate();
    String getCurrency();
    String getExchangeType();
    Date getExchangeRateEffectDate();
    Double getExchangeRate();
    BigDecimal getTotalAmount();
    String getRequester();
    String getDeliveryStatus();

    String getResponsibleId();
    Long getProcessInstanceId();
    String getState();

}
