package com.xdp.so.dto.response;

import com.xdp.so.model.SaleOrg;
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
@Schema(description = "Thông tin cơ bản cơ cấu tổ chức bán hàng")
public class BaseSoOrg implements Serializable {

    @Schema(description = "ID cơ cấu")
    private Long id;

    @Schema(description = "ID cơ cấu cha")
    private Long parentId;

    @Schema(description = "Mã cơ cấu")
    private String code;

    @Schema(description = "Tên cơ cấu")
    private String name;

    @Schema(description = "Loại cơ cấu")
    private String type;

    @Schema(description = "Mô tả cơ cấu")
    private String description;

    @Schema(description = "Trạng thái cơ cấu")
    private Integer status;

    public static BaseSoOrg of(SaleOrg purOrg) {
        return BaseSoOrg.builder()
                .id(purOrg.getId())
                .parentId(purOrg.getParentId())
                .code(purOrg.getCode())
                .name(purOrg.getName())
                .type(purOrg.getType())
                .description(purOrg.getDescription())
                .status(purOrg.getStatus())
                .build();
    }

}
