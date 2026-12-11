package com.xdp.so.intergration;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.md.sdk.dto.WarehouseDTO;
import com.xdp.md.sdk.shared.SiteSharedService;
import com.xdp.md.sdk.shared.WarehouseSharedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MdStorageCatalog {
    private static final int STORAGE_BATCH_SIZE = 1000;

    private final SiteSharedService siteSharedService;
    private final WarehouseSharedService warehouseSharedService;

    public Map<Long, SiteDTO> sitesByIds(RequestContext context, Set<Long> ids) {
        return batches(positiveIds(ids), STORAGE_BATCH_SIZE, batch ->
                siteSharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
    }

    public Map<String, SiteDTO> sitesByCodes(RequestContext context, Set<String> codes) {
        return batches(nonBlankCodes(codes), STORAGE_BATCH_SIZE, batch ->
                siteSharedService.findMapByCodes(context.getCompanyId(), context.getRequester(), batch));
    }

    public Map<Long, WarehouseDTO> warehousesByIds(RequestContext context, Set<Long> ids) {
        return batches(positiveIds(ids), STORAGE_BATCH_SIZE, batch ->
                warehouseSharedService.findMapByIds(context.getCompanyId(), context.getRequester(), batch));
    }

    public Map<String, WarehouseDTO> warehousesByCodes(RequestContext context, Set<String> codes) {
        return batches(nonBlankCodes(codes), STORAGE_BATCH_SIZE, batch ->
                warehouseSharedService.findMapByCodes(context.getCompanyId(), context.getRequester(), batch));
    }

    private static Set<Long> positiveIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        return ids.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Set<String> nonBlankCodes(Set<String> codes) {
        if (codes == null || codes.isEmpty()) return Set.of();
        return codes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(String::trim)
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
