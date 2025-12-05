package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceConditionMappingRequest {

    private List<Long> priceConditionIds;
    private List<PriceConditionMappingDTO> refers;
}
