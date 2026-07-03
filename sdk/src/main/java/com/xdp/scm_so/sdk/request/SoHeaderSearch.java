package com.xdp.scm_so.sdk.request;

// import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoHeaderSearch {

    @Builder.Default
    String keyword = "#";

    @Builder.Default
    Set<String> transCodes = Set.of("#");

    Instant fromDate;

    Instant toDate;

    Instant fromShippingDate;

    Instant toShippingDate;

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    Set<String> creators = Set.of("#");

    @Builder.Default
    Set<Integer> statuses = Set.of(-1);

    @Builder.Default
    Integer statusWork = -1;

}
