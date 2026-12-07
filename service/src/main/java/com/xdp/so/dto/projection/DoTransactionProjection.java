package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface DoTransactionProjection
        extends BaseTransactionInfo, RefInfo {

    BigDecimal getUsedQtyAtTime();

    BigDecimal getRemainQtyAtTime();

    String getTaxCode();

    BigDecimal getAmountBeforeTax();

    BigDecimal getAmountAfterTax();

    BigDecimal getDiscount();

    BigDecimal getTotalTaxAmount();

    Boolean getIsKeepStock();

}
