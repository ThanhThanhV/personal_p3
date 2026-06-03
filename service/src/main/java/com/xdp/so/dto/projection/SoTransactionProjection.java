package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface SoTransactionProjection extends BaseTransactionInfo, DiscountInfo {

    Long getPriceRuleId();

    BigDecimal getSellingPrice();

}

