package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public interface BaseTransactionInfo {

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
    BigDecimal getTotalAmount();

    String getDescription();

    /* Info Audit */
    Long getCompanyId();
    Instant getCreateDate();
    String getCreateBy();
    Instant getModifiedDate();
    String getUpdateBy();
    Long getVersion();
    Integer getStatus();

    /* Info Remaining */
    Double getTotalQuantity();
    Double getDraftQuantity();
    Double getUsedQuantity();
    Double getOtherDraftQuantity();
    Double getOtherUsedQuantity();
    Double getRemainingQuantity();

    Map<String,Object> getData();

}

