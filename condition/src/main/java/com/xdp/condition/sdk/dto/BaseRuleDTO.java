package com.xdp.condition.sdk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PROTECTED)
@Schema(description = "Base rule")
public class BaseRuleDTO {

    @Schema(description = "Id", example = "1001")
    Long id;

    @Schema(description = "Id công ty", example = "1")
    Long companyId;

    @Schema(description = "Id rule cha. Null nếu là node gốc", example = "1000")
    Long parentId;

    @Schema(description = "Id rule gốc của cây", example = "1000")
    Long rootId;

    @Schema(description = "Cấp trong cây rule", example = "2")
    Integer level;

    @Schema(description = "Đường dẫn cây dạng ltree", example = "1000.1001.1002")
    String path;

    @Schema(description = "Mã rule", example = "A1")
    String code;

    @Schema(description = "Tên rule", example = "Bảng giá toàn quốc")
    String name;

    @Schema(description = "Ngày bắt đầu hiệu lực", example = "2026-01-01T00:00:00+07:00")
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant fromDate;

    @Schema(description = "Ngày kết thúc hiệu lực. Null nghĩa là vô thời hạn", example = "2026-12-31T23:59:59+07:00", nullable = true)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant toDate;

    @Schema(description = "Độ ưu tiên rule. Số lớn hơn ưu tiên hơn", example = "10")
    Integer priority;

    @Schema(description = "Cách kế thừa từ cha", example = "OVERRIDE", allowableValues = {"OVERRIDE", "MERGE"})
    String inheritMode;

    @Schema(description = "Mô tả", example = "Áp dụng cho khách hàng miền Bắc")
    String description;

    @Schema(description = "Condition tree JSON cũ từ FE")
    Map<String, Object> configs;

    @Schema(description = "Trạng thái", example = "1")
    Integer status;

}