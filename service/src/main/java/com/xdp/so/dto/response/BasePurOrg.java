package com.xdp.so.dto.response;

import com.xdp.so.model.SaleOrg;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BasePurOrg implements Serializable {
    private Long id;
    private Long parentId;
    private String code;
    private String name;
    private String type;
    private String description;
    private Integer status;

    public static BasePurOrg of(SaleOrg purOrg) {
        return BasePurOrg.builder()
                .id(purOrg.getId())
                .parentId(purOrg.getParentId())
                .code(purOrg.getCode())
                .name(purOrg.getName())
                .type(purOrg.getType())
                .description(purOrg.getDescription())
                .status(purOrg.getStatus())
                .build();
    }
}
