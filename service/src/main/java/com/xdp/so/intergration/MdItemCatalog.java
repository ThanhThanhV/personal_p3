package com.xdp.so.intergration;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.CategoryDetailsDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.md.sdk.shared.CategorySharedService;
import com.xdp.md.sdk.shared.ItemSharedService;
import com.xdp.scm_inv.sdk.utils.CodeValidator;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MdItemCatalog {
    private static final int ITEM_BATCH_SIZE = 500;
    private static final int CATEGORY_BATCH_SIZE = 1000;
    private final ItemSharedService itemSharedService;
    private final CategorySharedService categorySharedService;

    public Map<String, ItemDTO> itemsByCodes(RequestContext context, Set<String> codes) {
        return batches(validCodes(codes), ITEM_BATCH_SIZE, batch ->
                itemSharedService.findMapByCodes(context.getCompanyId(), context.getRequester(), batch));
    }

    public Map<Long, ItemDTO> itemsByIds(RequestContext context, Set<Long> ids) {
        return batches(positiveIds(ids), ITEM_BATCH_SIZE, batch ->
                itemSharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
    }

    /**
     * Giữ đúng hành vi ItemClient.getMapByIds cũ: chỉ trả Item đang ACTIVE.
     * Các luồng dùng SharedItemAPI.getMapByIds vẫn gọi itemsByIds để giữ nguyên việc lấy mọi trạng thái.
     */
    public Map<Long, ItemDTO> activeItemsByIds(RequestContext context, Set<Long> ids) {
        Map<Long, ItemDTO> items = itemsByIds(context, ids);
        items.entrySet().removeIf(entry -> entry.getValue() == null || !Integer.valueOf(1).equals(entry.getValue().getStatus()));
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
            if (item.getId() != null && item.getId() > 0) itemIds.add(item.getId());
            if (item.getGoodsTypeId() != null && item.getGoodsTypeId() > 0) categoryIds.add(item.getGoodsTypeId());
            if (item.getGoodsGroupId() != null && item.getGoodsGroupId() > 0) categoryIds.add(item.getGoodsGroupId());
        }
        Map<Long, List<ItemExchangeDTO>> exchanges = batches(itemIds, ITEM_BATCH_SIZE, batch ->
                itemSharedService.findExchangeMapByItemIds(context.getCompanyId(), context.getRequester(), batch));
        Map<Long, CategoryDetailsDTO> categories = batches(categoryIds, CATEGORY_BATCH_SIZE, batch ->
                categorySharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
        for (ItemDTO item : items) {
            List<ItemExchangeDTO> activeExchanges = exchanges.getOrDefault(item.getId(), List.of()).stream()
                    .filter(e -> e != null && Integer.valueOf(1).equals(e.getStatus()))
                    .toList();
            item.setExchanges(activeExchanges);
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

    /**
     * Quy đổi từ 1 đơn vị bất kỳ sang các đơn vị khác theo đồ thị quy đổi của MD Item.
     * Đồng bộ hoàn toàn thuật toán của {@code UnitConverter.convertAll} / {@code MdUnitConverter.convertAll}:
     * chỉ đi theo chiều cấu hình {@code fromUnit -> toUnit}, chuẩn hóa đơn vị qua {@link CodeValidator},
     * bỏ qua quy đổi không active ({@code status != 1}) hoặc {@code rate <= 0}, và báo lỗi khi trùng đường đi ngắn nhất khác tỷ lệ.
     */
    public static Map<String, BigDecimal> convertAll(ItemDTO itemDTO, String unitBase, BigDecimal baseQuantity) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        if (unitBase == null || itemDTO == null || itemDTO.getExchanges() == null) {
            return result;
        }
        String normalizedBaseUnit = CodeValidator.validateAndNormalizeUnit(unitBase);

        List<ItemExchangeDTO> itemExchangeDTOs = itemDTO.getExchanges();
        if (ObjectUtils.isEmpty(itemExchangeDTOs)) {
            result.put(normalizedBaseUnit, baseQuantity);
            return result;
        }

        Map<String, List<ConversionEdge>> graph = buildGraph(itemExchangeDTOs);

        result.put(normalizedBaseUnit, baseQuantity);
        Map<String, Integer> depth = new HashMap<>();
        depth.put(normalizedBaseUnit, 0);
        Queue<String> queue = new ArrayDeque<>();
        queue.add(normalizedBaseUnit);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            BigDecimal qty = result.get(current);
            List<ConversionEdge> edges = graph.getOrDefault(current, List.of());
            for (ConversionEdge edge : edges) {
                BigDecimal converted = qty.multiply(edge.rate);
                if (!result.containsKey(edge.to)) {
                    result.put(edge.to, converted);
                    depth.put(edge.to, depth.get(current) + 1);
                    queue.add(edge.to);
                } else if (Objects.equals(depth.get(edge.to), depth.get(current) + 1)
                        && result.get(edge.to).compareTo(converted) != 0) {
                    throw new IllegalArgumentException(
                            "Ambiguous shortest conversion paths from " + normalizedBaseUnit + " to " + edge.to);
                }
            }
        }

        return result;
    }

    private static Map<String, List<ConversionEdge>> buildGraph(List<ItemExchangeDTO> exchanges) {
        Map<String, List<ConversionEdge>> graph = new HashMap<>();
        for (ItemExchangeDTO exchange : exchanges) {
            if (exchange == null
                    || exchange.getFromUnit() == null
                    || exchange.getToUnit() == null
                    || exchange.getRate() == null
                    || exchange.getRate().compareTo(BigDecimal.ZERO) <= 0
                    || (exchange.getStatus() != null && !Integer.valueOf(1).equals(exchange.getStatus()))) {
                continue;
            }
            graph.computeIfAbsent(CodeValidator.validateAndNormalizeUnit(exchange.getFromUnit()), k -> new ArrayList<>())
                    .add(new ConversionEdge(
                            CodeValidator.validateAndNormalizeUnit(exchange.getToUnit()),
                            exchange.getRate()));
        }
        return graph;
    }

    private record ConversionEdge(String to, BigDecimal rate) {
    }

    private static Set<Long> positiveIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        return ids.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Set<String> validCodes(Set<String> codes) {
        if (codes == null || codes.isEmpty()) return Set.of();
        return codes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(String::trim)
                .filter(c -> c.length() <= 128)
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
