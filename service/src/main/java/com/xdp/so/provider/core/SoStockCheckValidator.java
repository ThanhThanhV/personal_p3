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
 * Validator kiểm tra tồn kho khả dụng (available) khi lưu SO — logic Core.
 *
 * <p>Quy trình:
 * <ol>
 *   <li>Đọc {@code SoType.stockCheckEnabled / stockCheckAction} từ header.type</li>
 *   <li>Nếu không bật → return sớm</li>
 *   <li>Gom tất cả (itemCode, siteCode, warehouseCode) → gọi {@code SharedItemWarehouseAPI.getByMap()} 1 lần</li>
 *   <li>Cộng dồn qty theo composite key {@code unit#itemCode#siteCode#warehouseCode}</li>
 *   <li>So sánh với available → BLOCK (throw) hoặc WARNING (infoMessages)</li>
 * </ol>
 *
 * <p>Composite key bao gồm {@code unit} để nhất quán với pattern hiện có ở
 * {@code DoHeaderService.checkItemWarehouseQuantity()}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SoStockCheckValidator {

    private final SoTypeRepo soTypeRepo;
    private final SharedItemWarehouseAPI sharedItemWarehouseAPI;

    public void validate(
            RequestContext context,
            SoHeaderDTO header,
            List<SoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(transactions)) {
            return;
        }

        SoType soType = soTypeRepo.findByCompanyIdAndCode(context.getCompanyId(), header.getType())
                .orElse(null);
        if (soType == null || !Boolean.TRUE.equals(soType.getStockCheckEnabled())) {
            return;
        }

        ApplicationConstants.StockCheckAction action = resolveAction(soType.getStockCheckAction());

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
            log.warn("stockCheckAction '{}' không hợp lệ, mặc định dùng BLOCK", stockCheckAction);
            return ApplicationConstants.StockCheckAction.BLOCK;
        }
    }

    /**
     * Gom toàn bộ distinct (itemCode, siteCode, warehouseCode) rồi gọi API một lần.
     * Trả về null nếu gọi thất bại và đã xử lý hành động (BLOCK throw, WARNING warn).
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
            return sharedItemWarehouseAPI.getByMap(context, search);
        } catch (Exception e) {
            log.error("Lỗi khi gọi SharedItemWarehouseAPI.getByMap(): {}", e.getMessage(), e);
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

        for (SoTransactionDTO t : transactions) {
            String key = StringUtils.buildMultiKey(
                    t.getUnit(), t.getItemCode(), t.getSiteCode(), t.getWarehouseCode()
            );

            BigDecimal qty = ObjectUtils.defaultIfNull(t.getQuantity(), BigDecimal.ZERO);
            BigDecimal totalQty = accumulated.merge(key, qty, BigDecimal::add);

            ItemWarehouseDTO itemWarehouse = itemWarehouseMap.get(key);
            if (itemWarehouse == null) {
                handleNotFound(action, showError, infoMessages, t);
                continue;
            }

            BigDecimal available = ObjectUtils.defaultIfNull(itemWarehouse.getAvailable(), BigDecimal.ZERO);
            if (totalQty.compareTo(available) > 0) {
                handleExceeded(action, showError, infoMessages, t);
            }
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
        if (action == ApplicationConstants.StockCheckAction.BLOCK) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.so_transaction_not_found_item_warehouse
            );
        }
        handleInfoMessages(showError, infoMessages, t.getId(),
                "warehouseCode",
                ApplicationConstants.ValidationCode.so_transaction_not_found_item_warehouse);
    }

    private void handleExceeded(
            ApplicationConstants.StockCheckAction action,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages,
            SoTransactionDTO t
    ) {
        if (action == ApplicationConstants.StockCheckAction.BLOCK) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.so_transaction_check_value_quantity_exceed_item_warehouse
            );
        }
        handleInfoMessages(showError, infoMessages, t.getId(),
                "quantity",
                ApplicationConstants.ValidationCode.so_transaction_check_value_quantity_exceed_item_warehouse);
    }
}
