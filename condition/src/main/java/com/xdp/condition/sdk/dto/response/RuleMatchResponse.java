package com.xdp.condition.sdk.dto.response;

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
@Schema(description = "Kết quả match rule")
public class RuleMatchResponse {

    @Schema(description = "Id rule", example = "1001")
    Long id;

    @Schema(description = "Mã rule", example = "DISC_HN_VIP")
    String code;

    @Schema(description = "Tên rule", example = "Chiết khấu VIP Hà Nội")
    String name;

    @Schema(description = "Id cha", example = "1000")
    Long parentId;

    @Schema(description = "Id root", example = "1000")
    Long rootId;

    @Schema(description = "Level trong cây", example = "3")
    Integer level;

    @Schema(description = "Path cây", example = "1000.1001.1002")
    String path;

    @Schema(description = "Độ ưu tiên", example = "10")
    Integer priority;

    @Schema(description = "Ngày bắt đầu hiệu lực")
    Instant fromDate;

    @Schema(description = "Ngày kết thúc hiệu lực. Null là vô thời hạn")
    Instant toDate;

    @Schema(description = "Thứ tự ưu tiên sau khi sort", example = "1")
    Integer rank;

    @Schema(description = "Rule mặc định FE nên fill", example = "true")
    Boolean defaultSelected;

    @Schema(description = "Lý do chọn mặc định", example = "LEVEL_DESC_PRIORITY_DESC_FROM_DATE_DESC")
    String defaultReason;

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