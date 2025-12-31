package com.xdp.scm_so.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionTypeDTO extends XDPBaseDTO {
    private String code;
    private String name;
    private String fieldKey;
    private String description;
    private String application;
    private Map<String, Object> configs;
    private String sourceType; //api,custom

    public ConditionTypeDTO(Long id, String code, String name, String fieldKey, String description, Integer status, String application, String sourceType) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.fieldKey = fieldKey;
        this.description = description;
        this.status = status;
        this.application = application;
        this.sourceType = sourceType;
    }
}
