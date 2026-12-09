package com.xdp.so.intergration;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.CategoryDetailsDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.md.sdk.shared.CategorySharedService;
import com.xdp.md.sdk.shared.ItemSharedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class MdItemCatalog {
    private static final int ITEM_BATCH_SIZE = 500;
    private static final int CATEGORY_BATCH_SIZE = 1000;
    private final ItemSharedService itemSharedService;
    private final CategorySharedService categorySharedService;

    public Map<String, ItemDTO> itemsByCodes(RequestContext context, Set<String> codes) {
        return batches(codes, ITEM_BATCH_SIZE, batch ->
                itemSharedService.findMapByCodes(context.getCompanyId(), context.getRequester(), batch));
    }

    public Map<Long, ItemDTO> itemsByIds(RequestContext context, Set<Long> ids) {
        return batches(ids, ITEM_BATCH_SIZE, batch ->
                itemSharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
    }

    /**
     * Giữ đúng hành vi ItemClient.getMapByIds cũ: chỉ trả Item đang ACTIVE.
     * Các luồng dùng SharedItemAPI.getMapByIds vẫn gọi itemsByIds để giữ nguyên việc lấy mọi trạng thái.
     */
    public Map<Long, ItemDTO> activeItemsByIds(RequestContext context, Set<Long> ids) {
        Map<Long, ItemDTO> items = itemsByIds(context, ids);
        items.entrySet().removeIf(entry -> !Integer.valueOf(1).equals(entry.getValue().getStatus()));
        return items;
    }

    public Map<String, ItemDTO> itemsWithDetailsByCodes(RequestContext context, Set<String> codes) {
        Map<String, ItemDTO> items = itemsByCodes(context, codes);
        enrich(context, items.values());
        return items;
    }

    public Map<Long, ItemDTO> itemsWithDetailsByIds(RequestContext context, Set<Long> ids) {
        Map<Long, ItemDTO> items = itemsByIds(context, ids);
        enrich(context, items.values());
        return items;
    }

    public Map<Long, ItemDTO> activeItemsWithDetailsByIds(RequestContext context, Set<Long> ids) {
        Map<Long, ItemDTO> items = activeItemsByIds(context, ids);
        enrich(context, items.values());
        return items;
    }

    private void enrich(RequestContext context, Collection<ItemDTO> items) {
        if (items.isEmpty()) return;
        Set<Long> itemIds = new HashSet<>();
        Set<Long> categoryIds = new HashSet<>();
        for (ItemDTO item : items) {
            if (item.getId() != null) itemIds.add(item.getId());
            if (item.getGoodsTypeId() != null) categoryIds.add(item.getGoodsTypeId());
            if (item.getGoodsGroupId() != null) categoryIds.add(item.getGoodsGroupId());
        }
        Map<Long, List<ItemExchangeDTO>> exchanges = batches(itemIds, ITEM_BATCH_SIZE, batch ->
                itemSharedService.findExchangeMapByItemIds(context.getCompanyId(), context.getRequester(), batch));
        Map<Long, CategoryDetailsDTO> categories = batches(categoryIds, CATEGORY_BATCH_SIZE, batch ->
                categorySharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
        for (ItemDTO item : items) {
            item.setExchanges(exchanges.getOrDefault(item.getId(), List.of()));
            CategoryDetailsDTO goodsType = categories.get(item.getGoodsTypeId());
            if (goodsType != null && goodsType.getInfo() != null) {
                item.setItemType(goodsType.getInfo().getItemType());
            }
            CategoryDetailsDTO goodsGroup = categories.get(item.getGoodsGroupId());
            if (goodsGroup != null) {
                item.setGoodsGroupCode(goodsGroup.getCode());
                var info = goodsGroup.getInfo();
                item.setAccountId(info == null ? null : info.getAccountId());
                item.setRevenueAccount(info == null ? null : info.getRevenueAccount());
                item.setCogsAccount(info == null ? null : info.getCogsAccount());
            }
        }
    }

    private static <K, V> Map<K, V> batches(Set<K> selectors, int limit, Function<Set<K>, Map<K, V>> lookup) {
        Map<K, V> result = new HashMap<>();
        if (selectors == null || selectors.isEmpty()) return result;
        if (selectors.size() <= limit) {
            result.putAll(lookup.apply(selectors));
            return result;
        }
        List<K> keys = new ArrayList<>(selectors);
        for (int start = 0; start < keys.size(); start += limit) {
            result.putAll(lookup.apply(new HashSet<>(keys.subList(start, Math.min(start + limit, keys.size())))));
        }
        return result;
    }
}
