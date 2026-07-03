package com.xdp.so.stavian.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
public class StaSoHeaderExtData {
    String brokerCustomerCode;
    String consigneeCustomerCode;
    String deliveryAddressCode;
    Long incotermVersionId;
    Long incotermTermId;
    Long originPointId;
    Long destinationPointId;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
