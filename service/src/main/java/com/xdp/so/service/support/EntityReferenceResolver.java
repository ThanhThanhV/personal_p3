package com.xdp.so.service.support;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.api.SharedItemAPI;
import com.xdp.scm_inv.sdk.api.SharedSiteAPI;
import com.xdp.scm_inv.sdk.api.SharedWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EntityReferenceResolver {

    private final SharedItemAPI sharedItemAPI;
    private final SharedSiteAPI sharedSiteAPI;
    private final SharedWarehouseAPI sharedWarehouseAPI;

    /**
     * Phân giải Code sang ID khi lưu/cập nhật dữ liệu. Ưu tiên Code trước.
     */
    public void resolveItemSiteWarehouse(RequestContext context, Collection<? extends BaseTransactionDTO> records) {
        if (records == null || records.isEmpty()) return;

        Set<String> itemCodes = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        Set<String> siteCodes = new HashSet<>();
        Set<Long> siteIds = new HashSet<>();
        Set<String> warehouseCodes = new HashSet<>();
        Set<Long> warehouseIds = new HashSet<>();

        for (BaseTransactionDTO r : records) {
            if (r.getItemCode() != null && !r.getItemCode().isEmpty()) {
                itemCodes.add(r.getItemCode());
            } else if (r.getItemId() != null) {
                itemIds.add(r.getItemId());
            }

            if (r.getSiteCode() != null && !r.getSiteCode().isEmpty()) {
                siteCodes.add(r.getSiteCode());
            } else if (r.getSiteId() != null) {
                siteIds.add(r.getSiteId());
            }

            if (r.getWarehouseCode() != null && !r.getWarehouseCode().isEmpty()) {
                warehouseCodes.add(r.getWarehouseCode());
            } else if (r.getWarehouseId() != null) {
                warehouseIds.add(r.getWarehouseId());
            }
        }

        Map<String, ItemDTO> itemByCode = itemCodes.isEmpty() ? Map.of() : sharedItemAPI.getMapByCodes(context, itemCodes);
        Map<Long, ItemDTO> itemById = itemIds.isEmpty() ? Map.of() : sharedItemAPI.getMapByIds(context, itemIds);

        Map<String, SiteDTO> siteByCode = siteCodes.isEmpty() ? Map.of() : sharedSiteAPI.getMapByCodes(context, siteCodes);
        Map<Long, SiteDTO> siteById = siteIds.isEmpty() ? Map.of() : sharedSiteAPI.getMapByIds(context, siteIds);

        Map<String, WarehouseDTO> warehouseByCode = warehouseCodes.isEmpty() ? Map.of() : sharedWarehouseAPI.getMapByCodes(context, warehouseCodes);
        Map<Long, WarehouseDTO> warehouseById = warehouseIds.isEmpty() ? Map.of() : sharedWarehouseAPI.getMapByIds(context, warehouseIds);

        for (BaseTransactionDTO r : records) {
            // Item
            if (r.getItemCode() != null && !r.getItemCode().isEmpty()) {
                ItemDTO item = itemByCode.get(r.getItemCode());
                if (item != null) {
                    r.setItemId(item.getId());
                    r.setItemName(item.getName());
                }
            } else if (r.getItemId() != null) {
                ItemDTO item = itemById.get(r.getItemId());
                if (item != null) {
                    r.setItemCode(item.getCode());
                    r.setItemName(item.getName());
                }
            }

            // Site
            if (r.getSiteCode() != null && !r.getSiteCode().isEmpty()) {
                SiteDTO site = siteByCode.get(r.getSiteCode());
                if (site != null) {
                    r.setSiteId(site.getId());
                    r.setSiteName(site.getName());
                }
            } else if (r.getSiteId() != null) {
                SiteDTO site = siteById.get(r.getSiteId());
                if (site != null) {
                    r.setSiteCode(site.getCode());
                    r.setSiteName(site.getName());
                }
            }

            // Warehouse
            if (r.getWarehouseCode() != null && !r.getWarehouseCode().isEmpty()) {
                WarehouseDTO wh = warehouseByCode.get(r.getWarehouseCode());
                if (wh != null) {
                    r.setWarehouseId(wh.getId());
                    r.setWarehouseName(wh.getName());
                }
            } else if (r.getWarehouseId() != null) {
                WarehouseDTO wh = warehouseById.get(r.getWarehouseId());
                if (wh != null) {
                    r.setWarehouseCode(wh.getCode());
                    r.setWarehouseName(wh.getName());
                }
            }
        }
    }

    /** Snapshot master dùng lại cho enrich/validation, chỉ ba batch; vòng xử lý phía gọi không I/O. */
    public record References(Map<Long, ItemDTO> items, Map<Long, SiteDTO> sites,
                             Map<Long, WarehouseDTO> warehouses) {
    }

    public References loadReferencesByIds(RequestContext context,
                                          Collection<? extends BaseTransactionDTO> records) {
        if (records == null || records.isEmpty()) {
            return new References(Map.of(), Map.of(), Map.of());
        }

        Set<Long> itemIds = new HashSet<>();
        Set<Long> siteIds = new HashSet<>();
        Set<Long> warehouseIds = new HashSet<>();

        for (BaseTransactionDTO d : records) {
            if (d.getItemId() != null) itemIds.add(d.getItemId());
            if (d.getSiteId() != null) siteIds.add(d.getSiteId());
            if (d.getWarehouseId() != null) warehouseIds.add(d.getWarehouseId());
        }

        Map<Long, ItemDTO> itemById = itemIds.isEmpty() ? Map.of() : sharedItemAPI.getMapByIds(context, itemIds);
        Map<Long, SiteDTO> siteById = siteIds.isEmpty() ? Map.of() : sharedSiteAPI.getMapByIds(context, siteIds);
        Map<Long, WarehouseDTO> warehouseById = warehouseIds.isEmpty()
                ? Map.of() : sharedWarehouseAPI.getMapByIds(context, warehouseIds);
        return new References(itemById, siteById, warehouseById);
    }

    /** Map ngược ID sang Code/Name để trả DTO; giữ API cũ, dùng chung snapshot master theo batch. */
    public void fillCodesAndNames(RequestContext context, Collection<? extends BaseTransactionDTO> records) {
        if (records == null || records.isEmpty()) return;
        References snapshot = loadReferencesByIds(context, records);
        Map<Long, ItemDTO> itemById = snapshot.items();
        Map<Long, SiteDTO> siteById = snapshot.sites();
        Map<Long, WarehouseDTO> warehouseById = snapshot.warehouses();

        for (BaseTransactionDTO d : records) {
            if (d.getItemId() != null) {
                ItemDTO item = itemById.get(d.getItemId());
                if (item != null) {
                    d.setItemCode(item.getCode());
                    d.setItemName(item.getName());
                }
            }
            if (d.getSiteId() != null) {
                SiteDTO site = siteById.get(d.getSiteId());
                if (site != null) {
                    d.setSiteCode(site.getCode());
                    d.setSiteName(site.getName());
                }
            }
            if (d.getWarehouseId() != null) {
                WarehouseDTO wh = warehouseById.get(d.getWarehouseId());
                if (wh != null) {
                    d.setWarehouseCode(wh.getCode());
                    d.setWarehouseName(wh.getName());
                }
            }
        }
    }

    /**
     * Phân giải Site Code -> ID khi tìm kiếm.
     */
    public Long resolveSiteId(RequestContext context, Long siteId, String siteCode) {
        if (siteId != null && siteId != -1L) return siteId;
        if (siteCode != null && !siteCode.isEmpty() && !siteCode.equals("#")) {
            Map<String, SiteDTO> map = sharedSiteAPI.getMapByCodes(context, Set.of(siteCode));
            SiteDTO s = map.get(siteCode);
            if (s != null) return s.getId();
        }
        return null;
    }

    /**
     * Phân giải Warehouse Code -> ID khi tìm kiếm.
     */
    public Long resolveWarehouseId(RequestContext context, Long warehouseId, String warehouseCode) {
        if (warehouseId != null && warehouseId != -1L) return warehouseId;
        if (warehouseCode != null && !warehouseCode.isEmpty() && !warehouseCode.equals("#")) {
            Map<String, WarehouseDTO> map = sharedWarehouseAPI.getMapByCodes(context, Set.of(warehouseCode));
            WarehouseDTO w = map.get(warehouseCode);
            if (w != null) return w.getId();
        }
        return null;
    }

    /**
     * Phân giải Item Code -> ID khi tìm kiếm.
     */
    public Long resolveItemId(RequestContext context, Long itemId, String itemCode) {
        if (itemId != null && itemId != -1L) return itemId;
        if (itemCode != null && !itemCode.isEmpty() && !itemCode.equals("#")) {
            Map<String, ItemDTO> map = sharedItemAPI.getMapByCodes(context, Set.of(itemCode));
            ItemDTO i = map.get(itemCode);
            if (i != null) return i.getId();
        }
        return null;
    }

}
