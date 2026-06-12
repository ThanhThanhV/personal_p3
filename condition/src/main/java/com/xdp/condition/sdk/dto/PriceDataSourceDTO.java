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
public class PriceDataSourceDTO {

    private String sourceCode;
    private String sourceName;
    private String config;
    private Integer status;
    private String note;
}
