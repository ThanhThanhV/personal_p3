package com.xdp.so.stavian.dto.response;

import com.xdp.so.stavian.model.StaSoHeaderExt;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaSoHeaderExtResponse implements Serializable {

    private Long id;
    private Long soHeaderId;
    private Long brokerCustomerId;
    private Long consigneeCustomerId;
    private Long deliveryAddressId;
    private Integer status;

    public static StaSoHeaderExtResponse of(StaSoHeaderExt entity) {
        if (entity == null) {
            return null;
        }
        return StaSoHeaderExtResponse.builder()
                .id(entity.getId())
                .soHeaderId(entity.getSoHeaderId())
                .brokerCustomerId(entity.getBrokerCustomerId())
                .consigneeCustomerId(entity.getConsigneeCustomerId())
                .deliveryAddressId(entity.getDeliveryAddressId())
                .status(entity.getStatus())
                .build();
    }
}
