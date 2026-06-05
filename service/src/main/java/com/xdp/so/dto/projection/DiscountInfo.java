package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface DiscountInfo {

    Long getDiscountRuleId();

    BigDecimal getDiscountValue();

    BigDecimal getDiscountAmount();

    BigDecimal getDiscountPrice();

    // BigDecimal getTotalAmountDiscount();

}

