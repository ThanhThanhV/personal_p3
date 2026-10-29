package com.xdp.so.migrate.dto.refusage;

import com.xdp.so.migrate.dto.refusage.RefUsageMigrationIssue;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRow;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Kết quả một company; BLOCKED không thay dữ liệu, CHECKED chỉ đọc, SYNCED đã thay dữ liệu. "
        + "Hai danh sách chi tiết bị giới hạn bởi detailLimit, các bộ đếm luôn là tổng đầy đủ.")
public record RefUsageMigrationResult(
        @Schema(description = "Company từ cid", example = "137")
        Long companyId,

        @Schema(description = "Chế độ yêu cầu", example = "true")
        boolean checkOnly,

        @Schema(description = "Trạng thái đối soát/đồng bộ", allowableValues = {"CHECKED", "BLOCKED", "SYNCED"})
        String state,

        @Schema(description = "Số dòng SO/DO/GI đã đọc", example = "30")
        int scannedRows,

        @Schema(description = "Số usage cũ trong đúng hai cặp SO–DO/DO–INV-GI", example = "15")
        long existingRows,

        @Schema(description = "Số usage mới tính được; chỉ được ghi khi errorCount=0", example = "20")
        int expectedRows,

        @Schema(description = "Số usage cũ thực tế đã xóa; bằng 0 khi CHECKED/BLOCKED", example = "0")
        int deletedRows,

        @Schema(description = "Số usage thực tế đã ghi; bằng 0 khi CHECKED/BLOCKED", example = "0")
        int insertedRows,

        @Schema(description = "Tổng số lỗi, không bị cắt theo detailLimit", example = "0")
        int errorCount,

        @Schema(description = "true nếu danh sách lỗi chỉ chứa phần đầu", example = "false")
        boolean errorsTruncated,

        @Schema(description = "Danh sách lỗi chi tiết") List<RefUsageMigrationIssue> errors,
        @Schema(description = "Usage mẫu dự kiến, tối đa detailLimit phần tử; không phải danh sách để caller tự ghi")
        List<RefUsageMigrationRow> preview
) {
}
