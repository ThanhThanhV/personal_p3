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
    Instant getDocumentDate();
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

    BigDecimal getTotalAmountBeforeTax();
    BigDecimal getTotalAmountAfterTax();

    String getRequester();
    String getOrderStatus();

    Long getResponsibleId();

    Long getCashflowTypeId();
    Boolean getIsKeepStock();

    default String getPolicy() {
        return Boolean.TRUE.equals(getIsKeepStock()) ? "AUTO" : "NONE";
    }

}
