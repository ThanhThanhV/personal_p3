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

    /* Info Site */
    Long getSiteId();
    String getSiteCode();
    String getSiteName();

    /* Info Warehouse */
    Long getWarehouseId();
    String getWarehouseCode();
    String getWarehouseName();

    /* Info Location */
    Long getLocationId();
    String getLocationCode();
    String getLocationName();

    /* Info Lot */
    Long getLotId();
    String getLotCode();
    String getLotName();

    String getUnit();
    BigDecimal getQuantity();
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
    BigDecimal getTotalQuantity();
    BigDecimal getDraftQuantity();
    BigDecimal getUsedQuantity();
    BigDecimal getOtherDraftQuantity();
    BigDecimal getOtherUsedQuantity();
    BigDecimal getRemainingQuantity();

    Map<String,Object> getData();

}

