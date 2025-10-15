package com.xdp.so.dto.search;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BasicSearch {

    @Builder.Default
    String keyword = "#";

    @Builder.Default
    Integer status = -1;

    String type;

    public void setKeyword(String keyword) {
        this.keyword = keyword == null ? "#" : keyword;
    }

    public void setStatus(Integer status) {
        this.status = status == null ? -1 : status;
    }

}
