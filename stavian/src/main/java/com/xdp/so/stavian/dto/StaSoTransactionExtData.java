package com.xdp.so.stavian.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
public class StaSoTransactionExtData {
    String itemCategoryCode;
    String taxClassificationCode;
    String taxCode;
    String lotNo;
    String originPointCode;
    String destinationPointCode;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
