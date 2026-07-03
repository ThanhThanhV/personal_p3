package com.xdp.so.stavian.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
public class StaSoTransactionExtData {
    Long itemCategoryId;
    Long taxClassificationId;
    Long taxId;
    Long lotId;
    Long originPointId;
    Long destinationPointId;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
