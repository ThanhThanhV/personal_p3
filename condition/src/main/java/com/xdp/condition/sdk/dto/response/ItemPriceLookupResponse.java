package com.xdp.condition.sdk.dto.response;

import com.xdp.condition.sdk.model.ItemPrice;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemPriceLookupResponse {

    Long itemPriceId;

    Long itemId;

    String itemCode;

    String currency;

    String type;

    BigDecimal price;

    Instant fromDate;

    Instant toDate;

    public static ItemPriceLookupResponse of(ItemPrice entity) {
        if (entity == null) {
            return null;
        }

        return ItemPriceLookupResponse.builder()
                .itemPriceId(entity.getId())
                .itemId(entity.getItemId())
                .itemCode(entity.getItemCode())
                .currency(entity.getCurrency())
                .type(entity.getType())
                .price(entity.getPrice())
                .fromDate(entity.getFromDate())
                .toDate(entity.getToDate())
                .build();
    }

}