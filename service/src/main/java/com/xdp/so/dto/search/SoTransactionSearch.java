package com.xdp.so.dto.search;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class SoTransactionSearch extends BasicSearch {

    Long soHeaderId;

    @Builder.Default
    String itemCode = DEFAULT_STRING;

    @Builder.Default
    String siteCode = DEFAULT_STRING;

    @Builder.Default
    String warehouseCode = DEFAULT_STRING;

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode == null ? DEFAULT_STRING : itemCode;
    }

    public void setSiteCode(String siteCode) {
        this.siteCode = siteCode == null ? DEFAULT_STRING : siteCode;
    }

    public void setWarehouseCode(String warehouseCode) {
        this.warehouseCode = warehouseCode == null ? DEFAULT_STRING : warehouseCode;
    }

}
