package com.xdp.condition.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
public class PriceDataSourceFieldDTO extends XDPBaseDTO {

    private Long priceDataSourceId;
    private String fieldKey;
    private String fieldName;
    private String type;
    private String role;
    private Boolean isBase;
    private Boolean isFormula;
    private Boolean isJoin;
    private Integer priority;
    private Boolean isRequired;
}
