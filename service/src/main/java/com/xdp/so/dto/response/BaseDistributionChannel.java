package com.xdp.so.dto.response;

import com.xdp.so.model.DistributionChannel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin cơ bản kênh phân phối")
public class BaseDistributionChannel implements Serializable {

    @Schema(description = "ID kênh phân phối")
    private Long id;

    @Schema(description = "ID kênh cha")
    private Long parentId;

    @Schema(description = "Mã kênh phân phối")
    private String code;

    @Schema(description = "Tên kênh phân phối")
    private String name;

    @Schema(description = "Loại kênh")
    private String type;

    @Schema(description = "Mô tả kênh")
    private String description;

    @Schema(description = "Trạng thái kênh")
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
