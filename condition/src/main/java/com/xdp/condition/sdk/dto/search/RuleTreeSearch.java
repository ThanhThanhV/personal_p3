package com.xdp.condition.sdk.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Set;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload tìm kiếm tree rule")
public class RuleTreeSearch {

    // ===== Default constants =====
    static final String DEFAULT_STRING = "#";
    static final Long DEFAULT_LONG = -1L;
    static final Integer DEFAULT_INT = -1;
    static final Set<String> DEFAULT_STRING_SET = Set.of(DEFAULT_STRING);
    static final Set<Long> DEFAULT_LONG_SET = Set.of(DEFAULT_LONG);
    static final Set<Integer> DEFAULT_INT_SET = Set.of(DEFAULT_INT);

    @Builder.Default
    Long id = DEFAULT_LONG;

    @Schema(description = "Id node cha. Null để lấy node gốc", example = "1001", nullable = true)
    @Builder.Default
    Long parentId = DEFAULT_LONG;

    @Schema(description = "Từ khóa tìm kiếm theo code/name/description", example = "Hà Nội")
    @Builder.Default
    String keyword = DEFAULT_STRING;

    @Schema(description = "Trạng thái. -1 là tất cả", example = "1")
    @Builder.Default
    Integer status = DEFAULT_INT;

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
        return keyword == null || keyword.isBlank() ? DEFAULT_STRING : keyword.trim();
    }

    private void setKeyword(String keyword) {
        this.keyword = keyword == null || keyword.isBlank() ? DEFAULT_STRING : keyword.trim();
    }

    private void setId(Long id) {
        this.id = id == null ? DEFAULT_LONG : id;
    }

    private void setParentId(Long parentId) {
        this.parentId = parentId == null ? DEFAULT_LONG : parentId;
    }

    private void setStatus(Integer status) {
        this.status = status == null ? DEFAULT_INT : status;
    }

}