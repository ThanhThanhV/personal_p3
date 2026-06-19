package com.xdp.condition.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Request body cho các endpoint tạo mới / cập nhật toàn bộ chính sách giá trong 1 request.
 * Bọc cả 4 phần: thông tin chung (Tab 1), điều kiện (Tab 2), nguyên tắc (Tab 3), hiệu lực hàng hóa (Tab 4).
 */
@Data
@NoArgsConstructor
public class PricePolicyFullRequestDTO {

    @Schema(description = "Tab 1 — Thông tin chung. Bắt buộc.")
    private PricePolicyDTO general;

    @Schema(description = "Tab 2 — Cây điều kiện (nested map từ FE). Nullable — bỏ qua nếu null.")
    private Map<String, Object> conditions;

    @Schema(description = "Tab 3 — Nguyên tắc tính giá. Nullable — bỏ qua nếu null hoặc method trống.")
    private PricePolicyRuleDTO rule;

    @Schema(description = "Tab 4 — Cấu hình hiệu lực hàng hóa override theo scope. Nullable.")
    private List<PricePolicyItemEffectiveDTO> itemEffectives;
}
