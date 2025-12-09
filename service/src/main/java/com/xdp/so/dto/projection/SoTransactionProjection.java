package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.util.Date;

public interface SoTransactionProjection {

    Long getId();
    String getCode();
    Long getHeaderId();
    String getHeaderCode();

    /* Info Item */
    Long getItemId();
    String getItemCode();
    String getItemName();

    Long getSiteId();
    Long getWarehouseId();

    String getUnit();
    Double getQuantity();
    BigDecimal getUnitCost();
    BigDecimal getDiscount();
    BigDecimal getTotalAmountDiscount();
    BigDecimal getTotalAmount();

    String getDescription();

    /* Info Audit */
    Long getCompanyId();
    Date getCreateDate();
    String getCreateBy();
    Date getModifiedDate();
    String getUpdateBy();
    Long getVersion();
    Integer getStatus();

    /* Remaining Information */
    Double getTotalQuantity();
    Double getDraftQuantity();
    Double getUsedQuantity();
    Double getOtherDraftQuantity();
    Double getOtherUsedQuantity();
    Double getRemainingQuantity();

}
