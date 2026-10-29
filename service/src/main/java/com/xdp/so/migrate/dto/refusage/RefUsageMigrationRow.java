package com.xdp.so.migrate.dto.refusage;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Usage dự kiến sau quy đổi; quantity/unit thuộc dòng nguồn, "
        + "baseQuantity/baseUnit thuộc Item Kho")
public record RefUsageMigrationRow(
        @Schema(description = "SO hoặc DO", example = "DO")
        String sourceType,

        @Schema(description = "Mã phiếu nguồn", example = "DO-001")
        String sourceCode,

        @Schema(description = "ID dòng nguồn", example = "698983343651841")
        Long sourceTransId,

        @Schema(description = "DO hoặc INV-GI", example = "INV-GI")
        String targetType,

        @Schema(description = "Mã phiếu đích", example = "GI-001")
        String targetCode,

        @Schema(description = "ID dòng đích", example = "800001")
        Long targetTransId,

        @Schema(description = "Mã hàng dùng để đối chiếu liên service", example = "HH-001")
        String itemCode,

        @Schema(description = "Tên hàng", example = "Thép tấm")
        String itemName,

        @Schema(description = "Lượng sử dụng theo đơn vị nguồn", example = "2")
        BigDecimal quantity,

        @Schema(description = "Đơn vị của dòng nguồn", example = "BOX")
        String unit,

        @Schema(description = "Lượng sử dụng theo đơn vị gốc Item Kho", example = "20")
        BigDecimal baseQuantity,

        @Schema(description = "Đơn vị gốc Item Kho", example = "PCS")
        String baseUnit
) {
}
