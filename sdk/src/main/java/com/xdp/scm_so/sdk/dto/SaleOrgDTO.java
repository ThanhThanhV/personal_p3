package com.xdp.scm_so.sdk.dto;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrgDTO extends XDPBaseDTO {
    private Long parentId;
    private String code;
    private String name;
    private String description;
    private String type;
    private List<Long> orgs;

    public SaleOrgDTO(Long id, Long parentId,String code,String name,String type,Integer status){
        this.id = id;
        this.parentId = parentId;
        this.code = code;
        this.name = name;
        this.status = status;
        this.type = type;
    }
}
