package com.xdp.so.stavian.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
public class StaSoHeaderExtData {
    Long brokerCustomerId;
    Long consigneeCustomerId;
    Long deliveryAddressId;
    String incotermVersionId;
    String incotermTermId;
    Long originPointId;
    Long destinationPointId;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
