package com.xdp.condition.sdk.dto;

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
    private List<String> tags;

    public ConditionTypeDTO(String code, String application, String sourceType,Map<String,Object> configs,String fieldKey,List<String> tags) {
        this.code = code;
        this.application = application;
        this.sourceType = sourceType;
        this.configs = configs;
        this.fieldKey = fieldKey;
        this.tags = tags;
    }
}
