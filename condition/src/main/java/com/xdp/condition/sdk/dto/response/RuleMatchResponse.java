package com.xdp.condition.sdk.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.condition.sdk.model.BaseRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Kết quả rule match")
public class RuleMatchResponse {

    @Schema(description = "Id rule", example = "1001")
    Long id;

    @Schema(description = "Mã rule", example = "PRICE_HN_VIP")
    String code;

    @Schema(description = "Tên rule", example = "Bảng giá VIP Hà Nội")
    String name;

    @Schema(description = "Id cha", example = "1000")
    Long parentId;

    @Schema(description = "Id root", example = "1000")
    Long rootId;

    @Schema(description = "Level", example = "2")
    Integer level;

    @Schema(description = "Path cây", example = "1000.1001")
    String path;

    @Schema(description = "Độ ưu tiên", example = "10")
    Integer priority;

    @Schema(description = "Ngày bắt đầu hiệu lực")
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant fromDate;

    @Schema(description = "Ngày kết thúc hiệu lực")
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant toDate;

    public static RuleMatchResponse of(BaseRule rule) {
        if (rule == null) {
            return null;
        }

        return RuleMatchResponse.builder()
                .id(rule.getId())
                .code(rule.getCode())
                .name(rule.getName())
                .parentId(rule.getParentId())
                .rootId(rule.getRootId())
                .level(rule.getLevel())
                .path(rule.getPath())
                .priority(rule.getPriority())
                .fromDate(rule.getFromDate())
                .toDate(rule.getToDate())
                .build();
    }

}
