package com.xdp.so.stavian.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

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

    // #4 — strategy-like pricing block trên SO header (copy từ BID, editable).
    Map<String, Object> conditionGroups;
    List<Map<String, Object>> componentStructure;
    String sellPriceFormula;

    // #7/#8 — liên kết BID nguồn (1 BID ↔ 1 SO) + PO (1 BID/SO ↔ 1 PO).
    Long bidId;
    String bidCode;
    Long poId;
    String poCode;
}
