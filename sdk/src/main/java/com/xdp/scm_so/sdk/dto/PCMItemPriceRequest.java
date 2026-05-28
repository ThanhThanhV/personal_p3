package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Deprecated
@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PCMItemPriceRequest {
    private String priceConditionCode;
//    private String type; // include,exclude
//    private BigDecimal discountType;
//    private BigDecimal discountValue;
    private List<PCMItemPriceRequestDetail> items;
}
