package com.xdp.scm_so.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionDTO extends XDPBaseDTO {
    private String code;
    private String name;
    private String type;
    private String parentCode;
    private String description;
}
