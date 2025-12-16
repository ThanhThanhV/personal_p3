package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface DoTransactionProjection
        extends BaseTransactionInfo, RefInfo {

    String getTaxCode();

    BigDecimal getAmountBeforeTax();

    BigDecimal getAmountAfterTax();

    BigDecimal getDiscount();

    BigDecimal getTotalTaxAmount();

}
