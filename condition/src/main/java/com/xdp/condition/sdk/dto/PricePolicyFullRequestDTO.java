package com.xdp.condition.sdk.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request body cho các endpoint tạo mới / cập nhật toàn bộ chính sách giá trong 1 request.
 * Bọc cả 3 phần: thông tin chung (Tab 1), điều kiện (Tab 2), nguyên tắc (Tab 3).
 */
@Data
@NoArgsConstructor
public class PricePolicyFullRequestDTO {

    /** Tab 1 — Thông tin chung. Bắt buộc. */
    private PricePolicyDTO general;

    /**
     * Tab 2 — Cây điều kiện (nested map từ FE).
     * Nullable — bỏ qua nếu null.
     */
    private Map<String, Object> conditions;

    /**
     * Tab 3 — Nguyên tắc tính giá.
     * Nullable — bỏ qua nếu null hoặc {@code method} trống.
     */
    private PricePolicyRuleDTO rule;
}
