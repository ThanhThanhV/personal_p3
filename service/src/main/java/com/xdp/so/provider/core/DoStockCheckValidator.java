package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemWarehouseDTO;
import com.xdp.scm_inv.sdk.dto.search.ItemWarehouseSearch;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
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
 * Validator kiem tra ton kho kha dung (available) khi luu DO.
 *
 * <p>Quy trinh:
 * <ol>
 *   <li>Neu DO co isKeepStock = true hoac co transaction isKeepStock = true: Bat buoc kiem tra ton kha dung (available)</li>
 *   <li>Neu khong giu hang: Bo qua kiem tra ton kho khi luu</li>
 *   <li>Gom tat ca (itemCode, siteCode, warehouseCode) -> goi SharedItemWarehouseAPI.getByMap() 1 lan</li>
 *   <li>Cong don qty theo composite key unit#itemCode#siteCode#warehouseCode</li>
 *   <li>So sanh voi available -> Neu vuot ton, bao loi chi tiet tung hang hoa kem ton kha dung hien tai</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DoStockCheckValidator {

    private final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    private final EntityReferenceResolver entityReferenceResolver;

    public void validate(
            RequestContext context,
            DoHeaderDTO header,
            List<DoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(transactions) || header == null) {
            return;
        }

        boolean isHoldStock = Boolean.TRUE.equals(header.getIsKeepStock())
                || transactions.stream().anyMatch(t -> Boolean.TRUE.equals(t.getIsKeepStock()));

        if (!isHoldStock) {
            // Khong giu hang: bo qua kiem tra ton kho khi luu
            return;
        }

        // Phan giai ma neu co ID ma thieu ma
        boolean needsResolve = transactions.stream().anyMatch(t ->
                (ObjectUtils.isEmpty(t.getItemCode()) && t.getItemId() != null)
                || (ObjectUtils.isEmpty(t.getWarehouseCode()) && t.getWarehouseId() != null)
                || (ObjectUtils.isEmpty(t.getSiteCode()) && t.getSiteId() != null)
        );
        if (needsResolve && entityReferenceResolver != null) {
            entityReferenceResolver.fillCodesAndNames(context, transactions);
        }

        Map<String, ItemWarehouseDTO> itemWarehouseMap = fetchItemWarehouseMap(context, transactions, showError, infoMessages);
        if (itemWarehouseMap == null) {
            return;
        }

        accumulateAndCheck(transactions, itemWarehouseMap, showError, infoMessages);
    }

    private Map<String, ItemWarehouseDTO> fetchItemWarehouseMap(
            RequestContext context,
            List<DoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Set<String> itemCodes = new HashSet<>();
        Set<String> siteCodes = new HashSet<>();
        Set<String> warehouseCodes = new HashSet<>();

        for (DoTransactionDTO t : transactions) {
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
            log.error("Loi khi goi SharedItemWarehouseAPI.getByMap() cho DO: {}", e.getMessage(), e);
            throw new BusinessException(ApplicationConstants.ValidationCode.do_inventory_unavailable);
        }
    }

    private void accumulateAndCheck(
            List<DoTransactionDTO> transactions,
            Map<String, ItemWarehouseDTO> itemWarehouseMap,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Map<String, BigDecimal> accumulated = new HashMap<>();
        Map<String, DoTransactionDTO> representativeLines = new HashMap<>();

        for (DoTransactionDTO t : transactions) {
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
            DoTransactionDTO rep = representativeLines.get(key);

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
                handleNotFound(showError, infoMessages, rep);
                continue;
            }

            BigDecimal available = ObjectUtils.defaultIfNull(itemWarehouse.getAvailable(), BigDecimal.ZERO);
            if (totalQty.compareTo(available) > 0) {
                errorDetails.add(String.format("Hàng hóa [%s - %s] tại kho [%s]: Yêu cầu %s %s, vượt quá tồn khả dụng hiện tại là %s %s",
                        itCode, itemName, wh, totalQty.stripTrailingZeros().toPlainString(), unit,
                        available.stripTrailingZeros().toPlainString(), unit));
                handleExceeded(showError, infoMessages, rep);
            }
        }

        if (!errorDetails.isEmpty()) {
            StringBuilder sb = new StringBuilder("Số lượng yêu cầu vượt quá tồn kho khả dụng để thực hiện giữ hàng:\n");
            for (String detail : errorDetails) {
                sb.append("• ").append(detail).append("\n");
            }
            throw new BusinessException(sb.toString().trim());
        }
    }

    private void handleNotFound(boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages, DoTransactionDTO rep) {
        Long checkId = rep.getCheckId() != null ? rep.getCheckId() : rep.getId();
        handleInfoMessages(showError, infoMessages, checkId, "quantity",
                ApplicationConstants.ValidationCode.do_transaction_not_found_item_warehouse);
    }

    private void handleExceeded(boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages, DoTransactionDTO rep) {
        Long checkId = rep.getCheckId() != null ? rep.getCheckId() : rep.getId();
        handleInfoMessages(showError, infoMessages, checkId, "quantity",
                ApplicationConstants.ValidationCode.do_transaction_check_value_quantity_exceed_item_warehouse);
    }
}

