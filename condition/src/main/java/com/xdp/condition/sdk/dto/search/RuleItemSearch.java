package com.xdp.condition.sdk.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.Set;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload tìm kiếm rule item")
public class RuleItemSearch {

    static final String DEFAULT_STRING = "#";
    static final Long DEFAULT_LONG = -1L;
    static final Integer DEFAULT_INT = -1;
    static final Set<String> DEFAULT_STRING_SET = Set.of(DEFAULT_STRING);
    static final Set<Long> DEFAULT_LONG_SET = Set.of(DEFAULT_LONG);
    static final Set<Integer> DEFAULT_INT_SET = Set.of(DEFAULT_INT);

    @Schema(description = "Từ khóa tìm kiếm", example = "FOOD")
    @Builder.Default
    String keyword = DEFAULT_STRING;

    @Schema(description = "Phạm vi áp dụng", example = "ITEM_GROUP")
    @Builder.Default
    String applyType = DEFAULT_STRING;

    @Schema(description = "Mã nhóm hàng", example = "FOOD")
    @Builder.Default
    String itemGroup = DEFAULT_STRING;

    @Schema(description = "Id item price", example = "999")
    @Builder.Default
    Long itemPriceId = DEFAULT_LONG;

    @Schema(description = "Trạng thái. -1 là tất cả", example = "1")
    @Builder.Default
    Integer status = DEFAULT_INT;

    private String getKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? DEFAULT_STRING : keyword.trim();
    }

    private void setKeyword(String keyword) {
        this.keyword = keyword == null || keyword.isBlank() ? DEFAULT_STRING : keyword.trim();
    }

    private void setApplyType(String applyType) {
        this.applyType = applyType == null ? DEFAULT_STRING : applyType;
    }

    private void setItemGroup(String itemGroup) {
        this.itemGroup = itemGroup == null ? DEFAULT_STRING : itemGroup;
    }

    private void setItemPriceId(Long itemPriceId) {
        this.itemPriceId = itemPriceId == null ? DEFAULT_LONG : itemPriceId;
    }

    private void setStatus(Integer status) {
        this.status = status == null ? -1 : status;
    }

}