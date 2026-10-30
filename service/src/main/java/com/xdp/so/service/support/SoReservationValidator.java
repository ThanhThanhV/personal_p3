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
 * AUTO kiểm mã master và dữ liệu dòng trước workflow; Inventory quyết định đủ tồn theo bucket thực tế.
 * NONE/MANUAL chỉ kiểm dữ liệu dòng nội bộ, không nạp master hoặc gọi Kho để kiểm/giữ hàng.
 * AUTO nạp master một batch rồi map payload; không gọi query/API/save theo từng dòng.
 * Hủy AUTO chỉ phân giải mã để trả giữ cũ, không dùng cấu hình mới chặn đường hoàn giữ.
 */
@Service
@RequiredArgsConstructor
public class SoReservationValidator {
    private final EntityReferenceResolver references;

    public record Plan(AllocationPolicy policy, List<BaseTransactionDTO> lines) {
    }

    public Plan prepare(RequestContext context, SoHeader header, List<SoTransactionDTO> rows, boolean cancel) {
        AllocationPolicy policy;
        if (header.getIsKeepStock() != null) {
            policy = Boolean.TRUE.equals(header.getIsKeepStock()) ? AllocationPolicy.AUTO : AllocationPolicy.NONE;
        } else {
            Map<String, Object> configs = header.getConfigs() == null ? Map.of() : header.getConfigs();
            Object configured = configs.getOrDefault("policy", AllocationPolicy.AUTO.getValue());
            try {
                policy = AllocationPolicy.fromValue(configured == null ? null : configured.toString());
            } catch (IllegalArgumentException exception) {
                throw new BusinessException(ValidationCode.so_inventory_policy_invalid, header.getCode(), configured);
            }
        }
        if (policy != AllocationPolicy.AUTO) {
            // SO không giữ phải thông qua workflow độc lập với Kho, kể cả Kho đang lỗi/mất kết nối.
            // Chỉ quét dòng một lần để bảo vệ số lượng/đơn vị/identity nội bộ; GI sẽ kiểm DO và tồn sau.
            if (!cancel) {
                Set<Long> seen = new HashSet<>();
                for (SoTransactionDTO row : rows) {
                    validateLine(header, row, null, null, null, seen);
                }
            }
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
        validateLine(header, row, item, site, warehouse, seen);
    }

    /** Kiểm dòng thuần, không truy cập Kho; nhánh AUTO dùng nhãn master đã nạp để báo lỗi rõ hơn. */
    private void validateLine(SoHeader header, SoTransactionDTO row, ItemDTO item, SiteDTO site,
                              WarehouseDTO warehouse, Set<Long> seen) {
        if (row.getId() == null || row.getId() <= 0 || !seen.add(row.getId())
                || row.getHeaderId() != null && !Objects.equals(row.getHeaderId(), header.getId())
                || row.getQuantity() == null || row.getQuantity().signum() <= 0
                || StringUtils.isBlank(row.getUnit())
                || Objects.equals(row.getStatus(), ApplicationConstants.ENTITY_INACTIVE)) {
            throw new BusinessException(ValidationCode.so_inventory_line_invalid,
                    header.getCode(), row.getCode(),
                    item == null ? StringUtils.defaultIfBlank(row.getItemCode(), "—") : item.getCode(),
                    item == null ? StringUtils.defaultIfBlank(row.getItemName(), "—") : item.getName(),
                    site == null ? StringUtils.defaultIfBlank(row.getSiteCode(), "—") : site.getCode(),
                    warehouse == null ? StringUtils.defaultIfBlank(row.getWarehouseCode(), "—") : warehouse.getCode(),
                    row.getQuantity(), row.getUnit());
        }
    }
}
