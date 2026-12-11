package com.xdp.so.service.support;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.md.sdk.dto.WarehouseDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.intergration.MdStorageCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EntityReferenceResolver {

    private final MdItemCatalog mdItemCatalog;
    private final MdStorageCatalog mdStorageCatalog;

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

        Map<String, ItemDTO> itemByCode = itemCodes.isEmpty() ? Map.of() : mdItemCatalog.itemsByCodes(context, itemCodes);
        Map<Long, ItemDTO> itemById = itemIds.isEmpty() ? Map.of() : mdItemCatalog.itemsByIds(context, itemIds);

        Map<String, SiteDTO> siteByCode = siteCodes.isEmpty() ? Map.of() : mdStorageCatalog.sitesByCodes(context, siteCodes);
        Map<Long, SiteDTO> siteById = siteIds.isEmpty() ? Map.of() : mdStorageCatalog.sitesByIds(context, siteIds);

        Map<String, WarehouseDTO> warehouseByCode = warehouseCodes.isEmpty() ? Map.of() : mdStorageCatalog.warehousesByCodes(context, warehouseCodes);
        Map<Long, WarehouseDTO> warehouseById = warehouseIds.isEmpty() ? Map.of() : mdStorageCatalog.warehousesByIds(context, warehouseIds);

        for (BaseTransactionDTO r : records) {
            // Item
            if (r.getItemCode() != null && !r.getItemCode().isBlank()) {
                ItemDTO item = itemByCode.get(r.getItemCode().trim());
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
            if (r.getSiteCode() != null && !r.getSiteCode().isBlank()) {
                SiteDTO site = siteByCode.get(r.getSiteCode().trim());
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
            if (r.getWarehouseCode() != null && !r.getWarehouseCode().isBlank()) {
                WarehouseDTO wh = warehouseByCode.get(r.getWarehouseCode().trim());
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

        Map<Long, ItemDTO> itemById = itemIds.isEmpty() ? Map.of() : mdItemCatalog.itemsByIds(context, itemIds);
        Map<Long, SiteDTO> siteById = siteIds.isEmpty() ? Map.of() : mdStorageCatalog.sitesByIds(context, siteIds);
        Map<Long, WarehouseDTO> warehouseById = warehouseIds.isEmpty()
                ? Map.of() : mdStorageCatalog.warehousesByIds(context, warehouseIds);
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
        if (siteCode != null && !siteCode.isBlank()) {
            String trimmed = siteCode.trim();
            if (!trimmed.equals("#")) {
                Map<String, SiteDTO> map = mdStorageCatalog.sitesByCodes(context, Set.of(trimmed));
                SiteDTO s = map.get(trimmed);
                if (s != null) return s.getId();
            }
        }
        return null;
    }

    /**
     * Phân giải Warehouse Code -> ID khi tìm kiếm.
     */
    public Long resolveWarehouseId(RequestContext context, Long warehouseId, String warehouseCode) {
        if (warehouseId != null && warehouseId != -1L) return warehouseId;
        if (warehouseCode != null && !warehouseCode.isBlank()) {
            String trimmed = warehouseCode.trim();
            if (!trimmed.equals("#")) {
                Map<String, WarehouseDTO> map = mdStorageCatalog.warehousesByCodes(context, Set.of(trimmed));
                WarehouseDTO w = map.get(trimmed);
                if (w != null) return w.getId();
            }
        }
        return null;
    }

    /**
     * Phân giải Item Code -> ID khi tìm kiếm.
     */
    public Long resolveItemId(RequestContext context, Long itemId, String itemCode) {
        if (itemId != null && itemId != -1L) return itemId;
        if (itemCode != null && !itemCode.isBlank()) {
            String trimmed = itemCode.trim();
            if (!trimmed.equals("#")) {
                Map<String, ItemDTO> map = mdItemCatalog.itemsByCodes(context, Set.of(trimmed));
                ItemDTO i = map.get(trimmed);
                if (i != null) return i.getId();
            }
        }
        return null;
    }

}
