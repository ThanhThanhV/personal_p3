package com.xdp.so.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu cấu hình bộ sinh mã tự động")
public class CodeGeneratorRequest {

    @NotBlank(message = "Entity is required")
    @Schema(description = "Tên bảng/thực thể cần sinh mã")
    private String entity;

    @Builder.Default
    @Schema(description = "Loại sinh mã (ví dụ: DEFAULT)")
    private String type = "DEFAULT";

    @Schema(description = "Mẫu sinh mã (pattern)")
    private String pattern;

    @Schema(description = "Chu kỳ reset mã (ví dụ: YEARLY, MONTHLY)")
    private String reset;

    @Schema(description = "Chính sách sinh mã")
    private String policy;

    @Schema(description = "Số thứ tự hiện tại")
    private Long seq;

    @Builder.Default
    @Schema(description = "Số thứ tự khởi đầu")
    private Long initSeq = 0L;

    @NotNull(message = "Min sequence length is required")
    @Schema(description = "Độ dài tối thiểu của phần số tự tăng")
    private Integer minSeqLength;

    @NotNull(message = "Max sequence is required")
    @Schema(description = "Số thứ tự tối đa cho phép")
    private Long maxSeq;

    @Schema(description = "Trạng thái cấu hình")
    private Integer status;

    public String getPattern() {
        if (pattern != null) {
            return pattern.toUpperCase();
        }
        return null;
    }

}
