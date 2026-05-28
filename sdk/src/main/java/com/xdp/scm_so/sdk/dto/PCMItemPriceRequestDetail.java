package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Deprecated
@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PCMItemPriceRequestDetail {
    private Long itemPriceId;
    private String discountType;
    private BigDecimal discountValue;
    private String action; // grant,revoke
}
