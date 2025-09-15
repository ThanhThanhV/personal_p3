package com.xdp.so.dto.response;

import com.xdp.so.model.DistributionChannel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaseDistributionChannel implements Serializable {
    private Long id;
    private Long parentId;
    private String code;
    private String name;
    private String type;
    private String description;
    private Integer status;

    public static BaseDistributionChannel of(DistributionChannel distributionChannel) {
        return BaseDistributionChannel.builder()
                .id(distributionChannel.getId())
                .parentId(distributionChannel.getParentId())
                .code(distributionChannel.getCode())
                .name(distributionChannel.getName())
                .type(distributionChannel.getType())
                .description(distributionChannel.getDescription())
                .status(distributionChannel.getStatus())
                .build();
    }
}

