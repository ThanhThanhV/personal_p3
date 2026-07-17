package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin cơ cấu tổ chức bán hàng")
public class SaleOrgDTO extends XDPBaseDTO {

    @Schema(description = "ID đơn vị cha")
    private Long parentId;

    @Schema(description = "Mã cơ cấu")
    private String code;

    @Schema(description = "Tên cơ cấu")
    private String name;

    @Schema(description = "Diễn giải")
    private String description;

    @Schema(description = "Loại cơ cấu")
    private String type;

    @Schema(description = "Danh sách ID các cơ cấu trực thuộc")
    private List<Long> orgs;

    public SaleOrgDTO(Long id, Long parentId, String code, String name, String type, Integer status) {
        this.id = id;
        this.parentId = parentId;
        this.code = code;
        this.name = name;
        this.status = status;
        this.type = type;
    }

}
