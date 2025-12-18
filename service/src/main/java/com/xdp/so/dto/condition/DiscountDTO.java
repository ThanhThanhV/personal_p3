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

    public static DiscountDTO of(String type, BigDecimal value) {
        return DiscountDTO.builder().type(type).value(value).build();
    }
}
