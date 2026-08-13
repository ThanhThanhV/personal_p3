package com.xdp.condition.sdk.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Kết quả tính FORMULA cho một item (một join-key đã match).
 * Ba trạng thái: success (có giá), error (lỗi tính), skipped (thiếu dữ liệu nguồn biến → coi như không ra kết quả).
 * Tương tự {@code PriceCalculationEngine.CalculationResult} nhưng gắn với item của join-key.
 * {@code itemCode} là khóa join (đến từ nguồn dữ liệu); {@code itemId} là id thật của item,
 * resolve qua ItemClient — đây mới là source of truth khi ghi/tra {@code item_price}.
 */
public record FormulaItemResult(
        String itemCode,
        Long itemId,
        Long itemGroupId,
        Long categoryId,
        Long brandId,
        BigDecimal price,
        String trace,
        Map<String, Object> resolvedVariables,
        boolean skipped,
        String errorCode,
        String errorMessage
) {
    public boolean isSuccess() {
        return !skipped && errorCode == null;
    }

    public boolean isSkipped() {
        return skipped;
    }

    public static FormulaItemResult success(String itemCode, Long itemId,
                                            Long itemGroupId, Long categoryId, Long brandId,
                                            BigDecimal price, String trace, Map<String, Object> resolvedVariables) {
        return new FormulaItemResult(itemCode, itemId, itemGroupId, categoryId, brandId,
                price, trace, resolvedVariables, false, null, null);
    }

    public static FormulaItemResult error(String itemCode, String errorCode, String errorMessage) {
        return new FormulaItemResult(itemCode, null, null, null, null, null, null, null, false, errorCode, errorMessage);
    }

    public static FormulaItemResult skipped(String itemCode, String reason) {
        return new FormulaItemResult(itemCode, null, null, null, null, null, null, null, true, null, reason);
    }
}
