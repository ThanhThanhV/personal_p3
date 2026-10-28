package com.xdp.so.migrate.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dựng lại toàn bộ SO–DO và DO–GI của company trong cid từ chứng từ gốc. "
        + "Không sửa tồn, allocation, chứng từ hay usage của loại khác.")
public record RefUsageMigrationRequest(
        @Schema(description = "true: chỉ kiểm tra; false: kiểm lại và thay usage trong một transaction. Bắt buộc.",
                requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
        Boolean checkOnly,

        @Schema(description = "Giới hạn tổng dòng SO/DO/GI được đọc; mặc định 50000. Vượt giới hạn thì dừng, "
                + "không xử lý một phần.", minimum = "1", maximum = "200000", example = "50000")
        Integer maxRows,

        @Schema(description = "Số lỗi và số usage mẫu tối đa trả về cho từng danh sách; mặc định 200. "
                + "errorCount vẫn đếm đủ mọi lỗi.", minimum = "1", maximum = "2000", example = "200")
        Integer detailLimit
) {
    public int rowLimit() {
        return maxRows == null ? 50000 : maxRows;
    }

    public int resultLimit() {
        return detailLimit == null ? 200 : detailLimit;
    }
}
