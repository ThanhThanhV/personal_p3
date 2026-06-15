package com.xdp.condition.sdk.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormulaTreeNodeDTO {

    private String groupCode;
    private String groupName;
    private Integer status;
    private List<PricingFormulaDTO> formulas;
}
