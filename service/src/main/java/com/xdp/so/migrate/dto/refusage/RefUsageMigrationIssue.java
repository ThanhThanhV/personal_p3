package com.xdp.so.migrate.dto.refusage;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Lỗi đối soát; có mã phiếu/dòng/hàng và lượng để người vận hành sửa dữ liệu gốc")
public record RefUsageMigrationIssue(
        @Schema(description = "Mã phân loại lỗi ổn định", example = "SOURCE_EXCEEDED")
        String code,

        @Schema(description = "Loại dòng cần kiểm tra", example = "DO")
        String documentType,

        @Schema(description = "Mã phiếu", example = "DO-001")
        String documentCode,

        @Schema(description = "Mã dòng", example = "DO-001.1")
        String lineCode,

        @Schema(description = "Mã phiếu được tham chiếu", example = "SO-001")
        String referenceCode,

        @Schema(description = "Mã hàng", example = "HH-001")
        String itemCode,

        @Schema(description = "Tên hàng", example = "Thép tấm")
        String itemName,

        @Schema(description = "Mã nhà máy", example = "SITE-A")
        String siteCode,

        @Schema(description = "Mã kho", example = "WH-A")
        String warehouseCode,

        @Schema(description = "Lượng nguồn sau quy đổi, nếu xác định được", example = "100")
        BigDecimal sourceQuantity,

        @Schema(description = "Tổng lượng đã dùng sau quy đổi, nếu xác định được", example = "110")
        BigDecimal usedQuantity,

        @Schema(description = "Đơn vị của hai lượng kiểm tra", example = "PCS")
        String unit,

        @Schema(description = "Giải thích lỗi theo ngôn ngữ yêu cầu, kèm dữ liệu cụ thể")
        String message
) {
}
