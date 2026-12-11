package com.xdp.condition.sdk.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.CategoryDetailsDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.shared.CategorySharedService;
import com.xdp.md.sdk.shared.ItemSharedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConditionMdItemCatalog {
    private static final int ITEM_BATCH_SIZE = 500;

    private final ItemSharedService itemSharedService;
    private final CategorySharedService categorySharedService;

    /**
     * Giữ đúng hành vi ItemClient.getMapByID cũ: chỉ trả Item đang ACTIVE (status == 1).
     */
    public Map<Long, ItemDTO> activeItemsByIds(RequestContext context, Set<Long> ids) {
        Set<Long> validIds = positiveIds(ids);
        if (validIds.isEmpty()) return Map.of();

        Map<Long, ItemDTO> items = batches(validIds, ITEM_BATCH_SIZE, batch ->
                itemSharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
        items.entrySet().removeIf(entry -> entry.getValue() == null || !Integer.valueOf(1).equals(entry.getValue().getStatus()));
        return items;
    }

    /**
     * Giữ đúng hành vi ItemClient.getByCode cũ: không lọc status, trả cả goodsGroupCode.
     */
    public ItemDTO findByCodeWithGoodsGroup(RequestContext context, String code) {
        if (code == null || code.isBlank()) return null;
        String trimmed = code.trim();
        if (trimmed.length() > 128) return null;
        Map<String, ItemDTO> map = itemSharedService.findMapByCodes(
                context.getCompanyId(), context.getRequester(), Set.of(trimmed));
        ItemDTO item = map == null ? null : map.get(trimmed);
        if (item == null) return null;

        if ((item.getGoodsGroupCode() == null || item.getGoodsGroupCode().isBlank())
                && item.getGoodsGroupId() != null && item.getGoodsGroupId() > 0) {
            Map<Long, CategoryDetailsDTO> groups = categorySharedService.findMapByIds(
                    context.getCompanyId(), context.getRequester(), Set.of(item.getGoodsGroupId()));
            CategoryDetailsDTO group = groups == null ? null : groups.get(item.getGoodsGroupId());
            if (group != null) {
                item.setGoodsGroupCode(group.getCode());
            }
        }
        return item;
    }

    private static Set<Long> positiveIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        return ids.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static <K, V> Map<K, V> batches(Set<K> selectors, int limit, Function<Set<K>, Map<K, V>> lookup) {
        Map<K, V> result = new HashMap<>();
        if (selectors == null || selectors.isEmpty()) return result;
        if (selectors.size() <= limit) {
            Map<K, V> page = lookup.apply(selectors);
            if (page != null) result.putAll(page);
            return result;
        }
        List<K> keys = new ArrayList<>(selectors);
        for (int start = 0; start < keys.size(); start += limit) {
            Set<K> batch = new LinkedHashSet<>(keys.subList(start, Math.min(start + limit, keys.size())));
            Map<K, V> page = lookup.apply(batch);
            if (page != null) result.putAll(page);
        }
        return result;
    }
}
