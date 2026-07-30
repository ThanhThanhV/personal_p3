package com.xdp.so.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoForJobfileDto {

    Long id;
    String code;
    String name;
    String customerCode;
    Instant documentDate;
    BigDecimal totalAmountAfterTax;
    String currency;
    Instant createDate;
}
