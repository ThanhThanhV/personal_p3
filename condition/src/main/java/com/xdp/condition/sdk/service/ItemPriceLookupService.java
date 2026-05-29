package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.ItemPriceLookupResponse;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ItemPriceLookupService {

    final ItemPriceRepo itemPriceRepo;

    @Transactional(readOnly = true)
    public ItemPriceLookupResponse resolveBasePrice(
            Long companyId,
            RuleApplyItemRequest item,
            Instant documentDate
    ) {
        if (item == null) {
            return null;
        }

        if (item.getOriginalPrice() != null) {
            return ItemPriceLookupResponse.builder()
                    .itemId(item.getItemId())
                    .itemCode(item.getItemCode())
                    .currency(item.getCurrency())
                    .price(item.getOriginalPrice())
                    .type("ORIGINAL_PRICE")
                    .build();
        }

        return itemPriceRepo.findActivePrice(
                        companyId,
                        item.getItemId(),
                        item.getItemCode(),
                        item.getCurrency(),
                        documentDate
                )
                .stream()
                .findFirst()
                .map(ItemPriceLookupResponse::of)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<String, ItemPriceLookupResponse> resolveBasePrices(
            Long companyId,
            List<RuleApplyItemRequest> itemRequests,
            Instant documentDate
    ) {
        if (ObjectUtils.isEmpty(itemRequests)) {
            return Map.of();
        }

        Set<Long> itemIds = itemRequests.stream()
                .map(RuleApplyItemRequest::getItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> itemCodes = itemRequests.stream()
                .map(RuleApplyItemRequest::getItemCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> currencies = itemRequests.stream()
                .map(RuleApplyItemRequest::getCurrency)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<ItemPrice> prices = itemPriceRepo.findActivePrices(
                companyId,
                itemIds,
                itemCodes,
                currencies,
                documentDate
        );

        Map<String, ItemPriceLookupResponse> result = new LinkedHashMap<>();

        for (RuleApplyItemRequest itemRequest : itemRequests) {
            String key = buildKey(itemRequest);

            if (itemRequest.getOriginalPrice() != null) {
                result.put(
                        key,
                        ItemPriceLookupResponse.builder()
                                .itemId(itemRequest.getItemId())
                                .itemCode(itemRequest.getItemCode())
                                .currency(itemRequest.getCurrency())
                                .price(itemRequest.getOriginalPrice())
                                .type("ORIGINAL_PRICE")
                                .build()
                );
                continue;
            }

            prices.stream()
                    .filter(price -> matchItemPrice(price, itemRequest))
                    .findFirst()
                    .map(ItemPriceLookupResponse::of)
                    .ifPresent(price -> result.put(key, price));
        }

        return result;
    }

    public String buildKey(RuleApplyItemRequest item) {
        return "%s|%s|%s".formatted(
                item.getItemId(),
                item.getItemCode(),
                item.getCurrency()
        );
    }

    private boolean matchItemPrice(
            ItemPrice price,
            RuleApplyItemRequest item
    ) {
        boolean matchItemId = item.getItemId() != null
                && Objects.equals(price.getItemId(), item.getItemId());

        boolean matchItemCode = item.getItemCode() != null
                && Objects.equals(price.getItemCode(), item.getItemCode());

        boolean matchCurrency = item.getCurrency() == null
                || Objects.equals(price.getCurrency(), item.getCurrency());

        return (matchItemId || matchItemCode) && matchCurrency;
    }

}