package com.xdp.condition.sdk.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload tìm kiếm tree rule")
public class RuleTreeSearch {

    @Builder.Default
    Long id = -1L;

    @Schema(description = "Id node cha. Null để lấy node gốc", example = "1001", nullable = true)
    @Builder.Default
    Long parentId = -1L;

    @Schema(description = "Từ khóa tìm kiếm theo code/name/description", example = "Hà Nội")
    @Builder.Default
    String keyword = "#";

    @Schema(description = "Trạng thái. -1 là tất cả", example = "1")
    @Builder.Default
    Integer status = -1;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant fromDate;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant toDate;

    private String getKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? "#" : keyword.trim();
    }

    private void setKeyword(String keyword) {
        this.keyword = keyword == null || keyword.isBlank() ? "#" : keyword.trim();
    }

    private void setId(Long id) {
        this.id = id == null ? -1L : id;
    }

    private void setParentId(Long parentId) {
        this.parentId = parentId == null ? -1L : parentId;
    }

    private void setStatus(Integer status) {
        this.status = status == null ? -1 : status;
    }

}