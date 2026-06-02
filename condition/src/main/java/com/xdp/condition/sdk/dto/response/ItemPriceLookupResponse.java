package com.xdp.condition.sdk.dto.response;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.utils.ConditionConstants;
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

    Boolean priceFound;

    String priceSource;

    public static ItemPriceLookupResponse of(ItemPrice entity) {
        if (entity == null) {
            return notFound(null);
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
                .priceFound(true)
                .priceSource(ConditionConstants.PRICE_SOURCE_ITEM_PRICE)
                .build();
    }

    public static ItemPriceLookupResponse originalPrice(RuleApplyItemRequest item) {
        return ItemPriceLookupResponse.builder()
                .itemId(item.getItemId())
                .itemCode(item.getItemCode())
                .currency(item.getCurrency())
                .price(item.getOriginalPrice())
                .type(ConditionConstants.ORIGINAL_PRICE)
                .priceFound(true)
                .priceSource(ConditionConstants.PRICE_SOURCE_ORIGINAL_PRICE)
                .build();
    }

    public static ItemPriceLookupResponse notFound(RuleApplyItemRequest item) {
        return ItemPriceLookupResponse.builder()
                .itemId(item == null ? null : item.getItemId())
                .itemCode(item == null ? null : item.getItemCode())
                .currency(item == null ? null : item.getCurrency())
                .price(BigDecimal.ZERO)
                .priceFound(false)
                .priceSource(ConditionConstants.PRICE_SOURCE_ITEM_PRICE_NOT_FOUND)
                .build();
    }

}