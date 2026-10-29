package com.xdp.so.migrate.dto.refusage;

import com.xdp.so.migrate.constant.MigrationConstants.RefUsage;
import com.xdp.so.migrate.dto.common.MigrationKeyRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/** Request riêng của dựng lại usage; xác thực kế thừa request chung, không kéo policy vào planner. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Dựng lại toàn bộ SO–DO và DO–GI của company trong cid từ chứng từ gốc. "
        + "Không sửa tồn, allocation, chứng từ hay usage của loại khác.")
public class RefUsageMigrationRequest extends MigrationKeyRequest {

    @Schema(description = "true: chỉ kiểm tra; false: kiểm lại và thay usage trong một transaction. Bắt buộc.",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    private Boolean checkOnly;

    @Schema(description = "Giới hạn tổng dòng SO/DO/GI được đọc; mặc định 50000. Vượt giới hạn thì dừng, "
            + "không xử lý một phần.", minimum = "1", maximum = "200000", example = "50000")
    private Integer maxRows;

    @Schema(description = "Số lỗi và số usage mẫu tối đa trả về cho từng danh sách; mặc định 200. "
            + "errorCount vẫn đếm đủ mọi lỗi.", minimum = "1", maximum = "2000", example = "200")
    private Integer detailLimit;

    /** Giữ accessor nội bộ để quy hoạch package không thay thuật toán hiện hữu. */
    public Boolean checkOnly() {
        return checkOnly;
    }

    public int rowLimit() {
        return maxRows == null ? RefUsage.DEFAULT_MAX_ROWS : maxRows;
    }

    public int resultLimit() {
        return detailLimit == null ? RefUsage.DEFAULT_DETAIL_LIMIT : detailLimit;
    }
}
