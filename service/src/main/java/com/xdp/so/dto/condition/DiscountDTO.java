package com.xdp.so.dto.condition;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DiscountDTO {
    private String type;
    private BigDecimal value;
    private String currency;

    public static DiscountDTO of(String type, BigDecimal value, String currency) {
        return DiscountDTO.builder().type(type).value(value).currency(currency).build();
    }
}
