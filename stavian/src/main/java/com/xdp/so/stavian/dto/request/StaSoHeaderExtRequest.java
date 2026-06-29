package com.xdp.so.stavian.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class StaSoHeaderExtRequest {

    @NotNull
    private Long soHeaderId;

    private Long brokerCustomerId;
    private Long consigneeCustomerId;
    private Long deliveryAddressId;
}
