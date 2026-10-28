package com.xdp.so.service.support;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.model.SoHeader;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.AllocationPolicy;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import com.xdp.so.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Preflight SO kiểm mã master và dữ liệu dòng trước workflow; Inventory quyết định đủ tồn theo bucket thực tế.
 * Nạp master một batch rồi kiểm trong vòng map payload; không gọi query/API/save theo từng dòng.
 * Hủy chỉ phân giải mã để trả giữ cũ, không dùng cấu hình mới chặn đường hoàn giữ.
 */
@Service
@RequiredArgsConstructor
public class SoReservationValidator {
    private final EntityReferenceResolver references;

    public record Plan(AllocationPolicy policy, List<BaseTransactionDTO> lines) {
    }

    public Plan prepare(RequestContext context, SoHeader header, List<SoTransactionDTO> rows, boolean cancel) {
        Map<String, Object> configs = header.getConfigs() == null ? Map.of() : header.getConfigs();
        Object configured = configs.getOrDefault("policy", AllocationPolicy.AUTO.getValue());
        AllocationPolicy policy;
        try {
            policy = AllocationPolicy.fromValue(configured == null ? null : configured.toString());
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ValidationCode.so_inventory_policy_invalid, header.getCode(), configured);
        }
        if (cancel && policy != AllocationPolicy.AUTO) {
            return new Plan(policy, List.of());
        }

        EntityReferenceResolver.References snapshot = references.loadReferencesByIds(context, rows);
        Set<Long> seen = new HashSet<>();
        List<BaseTransactionDTO> payload = rows.stream().<BaseTransactionDTO>map(row -> {
            ItemDTO item = snapshot.items().get(row.getItemId());
            SiteDTO site = snapshot.sites().get(row.getSiteId());
            WarehouseDTO warehouse = snapshot.warehouses().get(row.getWarehouseId());
            if (item == null || site == null || warehouse == null
                    || StringUtils.isBlank(item.getCode()) || StringUtils.isBlank(site.getCode())
                    || StringUtils.isBlank(warehouse.getCode())) {
                throw new BusinessException(ValidationCode.so_inventory_scope_missing,
                        header.getCode(), row.getCode(), row.getItemName(),
                        item == null ? "—" : item.getCode(), site == null ? "—" : site.getCode(),
                        warehouse == null ? "—" : warehouse.getCode());
            }
            if (!cancel) {
                validate(header, row, item, site, warehouse, seen);
            }
            return BaseTransactionDTO.builder().headerCode(header.getCode()).headerId(header.getId())
                    .id(row.getId()).code(row.getCode()).itemCode(item.getCode()).itemName(item.getName())
                    .siteCode(site.getCode()).siteName(site.getName())
                    .warehouseCode(warehouse.getCode()).warehouseName(warehouse.getName())
                    .locationId(row.getLocationId()).locationCode(row.getLocationCode())
                    .quantity(row.getQuantity()).unit(row.getUnit()).build();
        }).toList();
        return new Plan(policy, payload);
    }

    private void validate(SoHeader header, SoTransactionDTO row, ItemDTO item, SiteDTO site,
                          WarehouseDTO warehouse, Set<Long> seen) {
        if (!Objects.equals(site.getStatus(), ApplicationConstants.ENTITY_ACTIVE)) {
            throw new BusinessException(ValidationCode.so_inventory_site_inactive,
                    header.getCode(), row.getCode(), item.getCode(), item.getName(), site.getCode(), site.getName(),
                    warehouse.getCode(), warehouse.getName());
        }

        // Cặp dữ liệu nguồn phải đúng; không tự sửa mã sai bằng master. Cờ cấu hình không thay thế tồn thực tế.
        if (!Objects.equals(item.getStatus(), ApplicationConstants.ENTITY_ACTIVE)
                || !Objects.equals(site.getStatus(), ApplicationConstants.ENTITY_ACTIVE)
                || !Objects.equals(warehouse.getStatus(), ApplicationConstants.ENTITY_ACTIVE)
                || !Objects.equals(warehouse.getSiteId(), site.getId())
                || StringUtils.isNotBlank(row.getItemCode()) && !row.getItemCode().equals(item.getCode())
                || StringUtils.isNotBlank(row.getSiteCode()) && !row.getSiteCode().equals(site.getCode())
                || StringUtils.isNotBlank(row.getWarehouseCode())
                && !row.getWarehouseCode().equals(warehouse.getCode())) {
            throw new BusinessException(ValidationCode.so_inventory_scope_invalid,
                    header.getCode(), row.getCode(), item.getCode(), item.getName(), site.getCode(), site.getName(),
                    warehouse.getCode(), warehouse.getName(), warehouse.getSiteCode(),
                    item.getStatus(), site.getStatus(), warehouse.getStatus(),
                    StringUtils.defaultIfBlank(row.getItemCode(), "—"),
                    StringUtils.defaultIfBlank(row.getSiteCode(), "—"),
                    StringUtils.defaultIfBlank(row.getWarehouseCode(), "—"));
        }
        if (row.getId() == null || row.getId() <= 0 || !seen.add(row.getId())
                || row.getHeaderId() != null && !Objects.equals(row.getHeaderId(), header.getId())
                || row.getQuantity() == null || row.getQuantity().signum() <= 0
                || StringUtils.isBlank(row.getUnit())
                || Objects.equals(row.getStatus(), ApplicationConstants.ENTITY_INACTIVE)) {
            throw new BusinessException(ValidationCode.so_inventory_line_invalid,
                    header.getCode(), row.getCode(), item.getCode(), item.getName(),
                    site.getCode(), warehouse.getCode(),
                    row.getQuantity(), row.getUnit());
        }
    }
}
