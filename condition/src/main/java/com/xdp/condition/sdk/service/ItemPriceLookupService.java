package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ItemPriceLookupService {

    final ItemPriceRepo itemPriceRepo;

    @Transactional(readOnly = true)
    public BigDecimal resolveBasePrice(
            Long companyId,
            RuleApplyItemRequest item,
            Instant documentDate
    ) {
        if (item.getOriginalPrice() != null) {
            return item.getOriginalPrice();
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
                .map(ItemPrice::getPrice)
                .orElse(BigDecimal.ZERO);
    }

}