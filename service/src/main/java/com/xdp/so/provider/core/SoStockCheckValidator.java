package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemWarehouseDTO;
import com.xdp.scm_inv.sdk.dto.search.ItemWarehouseSearch;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.model.SoType;
import com.xdp.so.repository.SoTypeRepo;
import com.xdp.so.service.support.EntityReferenceResolver;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;

/**
 * Validator kiem tra ton kho kha dung (available) khi luu SO.
 *
 * <p>Quy trinh:
 * <ol>
 *   <li>Doc configs.policy tu SO header: AUTO thi BLOCK; NONE thi bo qua kiem tra</li>
 *   <li>Neu khong co policy thi doc SoType.stockCheckEnabled / stockCheckAction</li>
 *   <li>Gom tat ca (itemCode, siteCode, warehouseCode) -> goi SharedItemWarehouseAPI.getByMap() 1 lan</li>
 *   <li>Cong don qty theo composite key unit#itemCode#siteCode#warehouseCode</li>
 *   <li>So sanh voi available -> Neu vuot ton, bao loi chi tiet tung hang hoa kem ton kha dung hien tai</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SoStockCheckValidator {

    private final SoTypeRepo soTypeRepo;
    private final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    private final EntityReferenceResolver entityReferenceResolver;

    public void validate(
            RequestContext context,
            SoHeaderDTO header,
            List<SoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(transactions) || header == null) {
            return;
        }

        // Phân giải mã (itemCode, warehouseCode, siteCode) nếu có ID mà thiếu mã
        boolean needsResolve = transactions.stream().anyMatch(t ->
                (ObjectUtils.isEmpty(t.getItemCode()) && t.getItemId() != null)
                || (ObjectUtils.isEmpty(t.getWarehouseCode()) && t.getWarehouseId() != null)
                || (ObjectUtils.isEmpty(t.getSiteCode()) && t.getSiteId() != null)
        );
        if (needsResolve && entityReferenceResolver != null) {
            entityReferenceResolver.fillCodesAndNames(context, transactions);
        }

        Object policyObj = header.getConfigs() != null ? header.getConfigs().get("policy") : null;
        String policy = policyObj != null ? policyObj.toString() : null;

        boolean isHoldStock = Boolean.TRUE.equals(header.getIsKeepStock()) || "AUTO".equalsIgnoreCase(policy);
        boolean isExplicitNone = Boolean.FALSE.equals(header.getIsKeepStock()) || "NONE".equalsIgnoreCase(policy);

        if (isExplicitNone) {
            // Khong giu hang: bo qua kiem tra ton kho
            return;
        }

        SoType soType = soTypeRepo.findByCompanyIdAndCode(context.getCompanyId(), header.getType())
                .orElse(null);

        ApplicationConstants.StockCheckAction action;
        if (isHoldStock) {
            // Co tich giu hang -> Bat buoc kiem tra va chan (BLOCK) neu thieu
            action = ApplicationConstants.StockCheckAction.BLOCK;
        } else {
            // Khong co cau hinh policy cu the thi kiem tra theo SoType neu co bat
            if (soType == null || !Boolean.TRUE.equals(soType.getStockCheckEnabled())) {
                return;
            }
            action = resolveAction(soType.getStockCheckAction());
        }

        Map<String, ItemWarehouseDTO> itemWarehouseMap = fetchItemWarehouseMap(context, transactions, action, showError, infoMessages);
        if (itemWarehouseMap == null) {
            return;
        }

        accumulateAndCheck(transactions, itemWarehouseMap, action, showError, infoMessages);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private ApplicationConstants.StockCheckAction resolveAction(String stockCheckAction) {
        try {
            return ApplicationConstants.StockCheckAction.valueOf(stockCheckAction);
        } catch (Exception e) {
            log.warn("stockCheckAction '{}' khong hop le, mac dinh dung BLOCK", stockCheckAction);
            return ApplicationConstants.StockCheckAction.BLOCK;
        }
    }

    /**
     * Gom toan bo distinct (itemCode, siteCode, warehouseCode) roi goi API mot lan.
     * Tra ve null neu goi that bai va da xu ly hanh dong (BLOCK throw, WARNING warn).
     */
    private Map<String, ItemWarehouseDTO> fetchItemWarehouseMap(
            RequestContext context,
            List<SoTransactionDTO> transactions,
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Set<String> itemCodes = new HashSet<>();
        Set<String> siteCodes = new HashSet<>();
        Set<String> warehouseCodes = new HashSet<>();

        for (SoTransactionDTO t : transactions) {
            if (ObjectUtils.isNotEmpty(t.getItemCode())) itemCodes.add(t.getItemCode());
            if (ObjectUtils.isNotEmpty(t.getSiteCode())) siteCodes.add(t.getSiteCode());
            if (ObjectUtils.isNotEmpty(t.getWarehouseCode())) warehouseCodes.add(t.getWarehouseCode());
        }

        try {
            ItemWarehouseSearch search = ItemWarehouseSearch.builder()
                    .itemCodes(itemCodes)
                    .siteCodes(siteCodes)
                    .warehouseCodes(warehouseCodes)
                    .build();
            Map<String, ItemWarehouseDTO> rawMap = sharedItemWarehouseAPI.getByMap(context, search);
            if (rawMap == null) {
                return Collections.emptyMap();
            }

            // Chuan hoa re-index map de tra cuu theo codes
            Map<String, ItemWarehouseDTO> normalizedMap = new HashMap<>();
            for (ItemWarehouseDTO dto : rawMap.values()) {
                if (dto == null) continue;
                String withUnitKey = StringUtils.buildMultiKey(
                        dto.getUnit(), dto.getItemCode(), dto.getSiteCode(), dto.getWarehouseCode()
                );
                normalizedMap.put(withUnitKey, dto);

                String noUnitKey = StringUtils.buildMultiKey(
                        dto.getItemCode(), dto.getSiteCode(), dto.getWarehouseCode()
                );
                normalizedMap.putIfAbsent(noUnitKey, dto);
            }
            return normalizedMap;
        } catch (Exception e) {
            log.error("Loi khi goi SharedItemWarehouseAPI.getByMap(): {}", e.getMessage(), e);
            handleServiceUnavailable(action, showError, infoMessages, transactions);
            return null;
        }
    }

    private void accumulateAndCheck(
            List<SoTransactionDTO> transactions,
            Map<String, ItemWarehouseDTO> itemWarehouseMap,
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Map<String, BigDecimal> accumulated = new HashMap<>();
        Map<String, SoTransactionDTO> representativeLines = new HashMap<>();

        for (SoTransactionDTO t : transactions) {
            String key = StringUtils.buildMultiKey(
                    t.getUnit(), t.getItemCode(), t.getSiteCode(), t.getWarehouseCode()
            );

            BigDecimal qty = ObjectUtils.defaultIfNull(t.getQuantity(), BigDecimal.ZERO);
            accumulated.merge(key, qty, BigDecimal::add);
            representativeLines.putIfAbsent(key, t);
        }

        List<String> errorDetails = new ArrayList<>();

        for (Map.Entry<String, BigDecimal> entry : accumulated.entrySet()) {
            String key = entry.getKey();
            BigDecimal totalQty = entry.getValue();
            SoTransactionDTO rep = representativeLines.get(key);

            ItemWarehouseDTO itemWarehouse = itemWarehouseMap.get(key);
            if (itemWarehouse == null) {
                String noUnitKey = StringUtils.buildMultiKey(
                        rep.getItemCode(), rep.getSiteCode(), rep.getWarehouseCode()
                );
                itemWarehouse = itemWarehouseMap.get(noUnitKey);
            }

            String itCode = ObjectUtils.isNotEmpty(rep.getItemCode()) ? rep.getItemCode() : (rep.getItemId() != null ? String.valueOf(rep.getItemId()) : "—");
            String itemName = ObjectUtils.isNotEmpty(rep.getItemName()) ? rep.getItemName() : itCode;
            String unit = ObjectUtils.isNotEmpty(rep.getUnit()) ? rep.getUnit() : "";
            String wh = ObjectUtils.isNotEmpty(rep.getWarehouseCode()) ? rep.getWarehouseCode() : "—";

            if (itemWarehouse == null) {
                errorDetails.add(String.format("Hàng hóa [%s - %s] tại kho [%s]: Không tìm thấy dữ liệu tồn kho (Tồn khả dụng: 0 %s)",
                        itCode, itemName, wh, unit));
                handleNotFound(action, showError, infoMessages, rep);
                continue;
            }

            BigDecimal available = ObjectUtils.defaultIfNull(itemWarehouse.getAvailable(), BigDecimal.ZERO);
            if (totalQty.compareTo(available) > 0) {
                errorDetails.add(String.format("Hàng hóa [%s - %s] tại kho [%s]: Yêu cầu %s %s, vượt quá tồn khả dụng hiện tại là %s %s",
                        itCode, itemName, wh, totalQty.stripTrailingZeros().toPlainString(), unit,
                        available.stripTrailingZeros().toPlainString(), unit));
                handleExceeded(action, showError, infoMessages, rep);
            }
        }

        if (action == ApplicationConstants.StockCheckAction.BLOCK && !errorDetails.isEmpty()) {
            StringBuilder sb = new StringBuilder("Số lượng yêu cầu vượt quá tồn kho khả dụng để thực hiện giữ hàng:\n");
            for (String detail : errorDetails) {
                sb.append("• ").append(detail).append("\n");
            }
            throw new BusinessException(sb.toString().trim());
        }
    }

    private void handleServiceUnavailable(
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages,
            List<SoTransactionDTO> transactions
    ) {
        if (action == ApplicationConstants.StockCheckAction.BLOCK) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.so_transaction_stock_check_service_unavailable
            );
        }
        transactions.forEach(t ->
                handleInfoMessages(showError, infoMessages, t.getId(),
                        "warehouseCode",
                        ApplicationConstants.ValidationCode.so_transaction_stock_check_service_unavailable)
        );
    }

    private void handleNotFound(
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages,
            SoTransactionDTO t
    ) {
        if (action != ApplicationConstants.StockCheckAction.BLOCK) {
            handleInfoMessages(showError, infoMessages, t.getId(),
                    "warehouseCode",
                    ApplicationConstants.ValidationCode.so_transaction_not_found_item_warehouse);
        }
    }

    private void handleExceeded(
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages,
            SoTransactionDTO t
    ) {
        if (action != ApplicationConstants.StockCheckAction.BLOCK) {
            handleInfoMessages(showError, infoMessages, t.getId(),
                    "quantity",
                    ApplicationConstants.ValidationCode.so_transaction_check_value_quantity_exceed_item_warehouse);
        }
    }
}
