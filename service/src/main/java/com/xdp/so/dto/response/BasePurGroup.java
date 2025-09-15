package com.xdp.so.dto.response;

import com.xdp.so.model.Division;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BasePurGroup implements Serializable {
    private Long id;
    private Long parentId;
    private String code;
    private String name;
    private String type;
    private String description;
    private Integer status;

    public static BasePurGroup of(Division purGroup) {
        return BasePurGroup.builder()
                .id(purGroup.getId())
                .parentId(purGroup.getParentId())
                .code(purGroup.getCode())
                .name(purGroup.getName())
                .type(purGroup.getType())
                .description(purGroup.getDescription())
                .status(purGroup.getStatus())
                .build();
    }
}
