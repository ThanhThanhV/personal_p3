package com.xdp.so.dto.response;

import com.xdp.so.model.Division;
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
@Schema(description = "Thông tin cơ bản nhóm bán hàng")
public class BaseSoGroup implements Serializable {

    @Schema(description = "ID nhóm bán hàng")
    private Long id;

    @Schema(description = "ID nhóm cha")
    private Long parentId;

    @Schema(description = "Mã nhóm bán hàng")
    private String code;

    @Schema(description = "Tên nhóm bán hàng")
    private String name;

    @Schema(description = "Loại nhóm")
    private String type;

    @Schema(description = "Mô tả nhóm")
    private String description;

    @Schema(description = "Trạng thái nhóm")
    private Integer status;

    public static BaseSoGroup of(Division purGroup) {
        return BaseSoGroup.builder()
                .id(purGroup.getId())
                .parentId(purGroup.getParentId())
                .code(purGroup.getCode())
                .name(purGroup.getName())
                .type(purGroup.getType())
                .description(purGroup.getDescription())
                .status(purGroup.getStatus())
                .build();
    }

}
