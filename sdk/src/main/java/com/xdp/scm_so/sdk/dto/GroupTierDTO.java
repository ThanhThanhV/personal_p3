package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class GroupTierDTO extends XDPBaseDTO {
    private String type;
    private String code;
    private String name;
    private String description;
    private Integer level;
}
