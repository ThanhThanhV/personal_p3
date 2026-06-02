package com.xdp.so.dto.projection;

import java.math.BigDecimal;

public interface DiscountInfo {

    BigDecimal getDiscount();

    BigDecimal getDiscountedPrice();

    BigDecimal getTotalAmountDiscount();

}

