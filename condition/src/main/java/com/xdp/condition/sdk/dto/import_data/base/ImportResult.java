package com.xdp.condition.sdk.dto.import_data.base;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Kết quả import dữ liệu")
public class ImportResult {

    @Schema(description = "Import thành công hay không", example = "true")
    @Builder.Default
    boolean success = false;

    @Schema(description = "Số lượng bản ghi import thành công", example = "10")
    @Builder.Default
    int successCount = 0;

    @Schema(description = "Tổng số bản ghi import", example = "12")
    @Builder.Default
    int totalCount = 0;

    @Schema(description = "Danh sách lỗi import")
    ImportErrors errors;

    public static ImportResult success(int totalCount) {
        return ImportResult.builder()
                .success(true)
                .successCount(totalCount)
                .totalCount(totalCount)
                .build();
    }

    public static ImportResult errors(
            int successCount,
            int totalCount,
            ImportErrors errors
    ) {
        return ImportResult.builder()
                .success(false)
                .successCount(successCount)
                .totalCount(totalCount)
                .errors(errors)
                .build();
    }

    public static ImportResult empty() {
        return ImportResult.builder()
                .success(true)
                .successCount(0)
                .totalCount(0)
                .build();
    }

}