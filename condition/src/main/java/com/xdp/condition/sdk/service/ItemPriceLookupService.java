package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.ItemPriceLookupResponse;
import com.xdp.condition.sdk.model.BaseRuleLine;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.TextUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ItemPriceLookupService {

    ItemPriceRepo itemPriceRepo;
    ItemClient itemClient;

    public void updateItem(
            RequestContext context,
            BaseRuleLine line
    ) {
        if (line == null || line.getItemPriceId() == null) {
            return;
        }

        ItemPrice itemPrice = itemPriceRepo.findByCompanyIdAndId(
                        context.getCompanyId(),
                        line.getItemPriceId()
                )
                .orElseThrow(() -> new BusinessException("item_price_not_found"));

        line.setItemId(itemPrice.getItemId());
        line.setItemCode(itemPrice.getItemCode());

        ItemDTO itemDTO = itemClient.getById(context, itemPrice.getItemId()).orElse(null);
        if (ObjectUtils.isNotEmpty(itemDTO)) {
            line.setItemGroupCode(itemDTO.getGoodsGroupCode());
        }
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

        Set<Long> itemPriceIds = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        Set<String> itemCodes = new HashSet<>();
        Set<String> currencies = new HashSet<>();

        for (RuleApplyItemRequest item : itemRequests) {
            if (item.getItemPriceId() != null) {
                itemPriceIds.add(item.getItemPriceId());
            } else {
                if (item.getItemId() != null) {
                    itemIds.add(item.getItemId());
                }

                if (ObjectUtils.isNotEmpty(item.getItemCode())) {
                    itemCodes.add(item.getItemCode());
                }

                if (ObjectUtils.isNotEmpty(item.getCurrency())) {
                    currencies.add(item.getCurrency());
                }
            }
        }

        if (itemIds.isEmpty()) {
            itemIds = Set.of(-1L);
        }

        if (itemCodes.isEmpty()) {
            itemCodes = Set.of("#");
        }

        if (currencies.isEmpty()) {
            currencies = Set.of("#");
        }

        Map<Long, ItemPrice> priceById = ObjectUtils.isEmpty(itemPriceIds)
                ? Map.of()
                : itemPriceRepo.findByCompanyIdAndIdInAndStatus(
                        companyId,
                        itemPriceIds,
                        ConditionConstants.ACTIVE
                )
                .collect(Collectors.toMap(
                        ItemPrice::getId,
                        Function.identity(),
                        (a, b) -> a
                ));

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

            ItemPriceLookupResponse lookup;

            if (itemRequest.getOriginalPrice() != null) {
                lookup = ItemPriceLookupResponse.originalPrice(itemRequest);
            } else if (itemRequest.getItemPriceId() != null) {
                ItemPrice itemPrice = priceById.get(itemRequest.getItemPriceId());

                lookup = itemPrice == null
                        ? ItemPriceLookupResponse.notFound(itemRequest)
                        : ItemPriceLookupResponse.of(itemPrice);
            } else {
                lookup = prices.stream()
                        .filter(price -> matchItemPrice(price, itemRequest))
                        .findFirst()
                        .map(ItemPriceLookupResponse::of)
                        .orElseGet(() -> ItemPriceLookupResponse.notFound(itemRequest));
            }

            result.put(key, lookup);
        }

        return result;
    }

    public String buildKey(RuleApplyItemRequest item) {
        return "%s|%s|%s".formatted(
                item.getItemId(),
                TextUtils.stringKey(item.getItemCode()),
                TextUtils.stringKey(item.getCurrency())
        );
    }

    private boolean matchItemPrice(
            ItemPrice price,
            RuleApplyItemRequest item
    ) {
        boolean matchItemId = item.getItemId() != null
                && Objects.equals(price.getItemId(), item.getItemId());

        boolean matchItemCode = ObjectUtils.isNotEmpty(item.getItemCode())
                && TextUtils.equalsIgnoreCase(price.getItemCode(), item.getItemCode());

        boolean matchCurrency = ObjectUtils.isEmpty(item.getCurrency())
                || TextUtils.equalsIgnoreCase(price.getCurrency(), item.getCurrency());

        return (matchItemId || matchItemCode) && matchCurrency;
    }

}