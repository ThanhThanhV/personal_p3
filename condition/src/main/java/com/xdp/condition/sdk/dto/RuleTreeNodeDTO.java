package com.xdp.condition.sdk.dto;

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
@Schema(description = "Node tree dạng flat để FE tự build tree")
public class RuleTreeNodeDTO {

    Long id;
    Long parentId;
    Long rootId;

    String code;
    String name;

    Integer level;
    String path;

    Instant fromDate;
    Instant toDate;

    Integer priority;
    Integer status;

    @Schema(description = "Node này còn con hay không")
    Boolean hasChildren;

    @Schema(description = "Node này có match keyword search hay không")
    Boolean matched;

    public static RuleTreeNodeDTO of(BaseRule entity, Boolean hasChildren, Boolean matched) {
        return RuleTreeNodeDTO.builder()
                .id(entity.getId())
                .parentId(entity.getParentId())
                .rootId(entity.getRootId())
                .code(entity.getCode())
                .name(entity.getName())
                .level(entity.getLevel())
                .path(entity.getPath())
                .fromDate(entity.getFromDate())
                .toDate(entity.getToDate())
                .priority(entity.getPriority())
                .status(entity.getStatus())
                .hasChildren(Boolean.TRUE.equals(hasChildren))
                .matched(Boolean.TRUE.equals(matched))
                .build();
    }

}
