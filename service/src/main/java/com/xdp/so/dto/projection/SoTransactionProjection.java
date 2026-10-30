package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface SoTransactionProjection extends BaseTransactionInfo, DiscountInfo {

    String getTaxCode();

    BigDecimal getTaxRate();

    Long getPriceRuleId();

    BigDecimal getSellingPrice();

    BigDecimal getTotalAmountBeforeTax();

    BigDecimal getTotalAmountAfterTax();

    String getSoPolicy();

}

