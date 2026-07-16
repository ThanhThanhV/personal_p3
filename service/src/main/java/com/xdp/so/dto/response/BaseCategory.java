package com.xdp.so.dto.response;

import com.xdp.so.model.Category;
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
@Schema(description = "Thông tin cơ bản danh mục")
public class BaseCategory implements Serializable {

    @Schema(description = "ID danh mục")
    private Long id;

    @Schema(description = "Mã danh mục")
    private String code;

    @Schema(description = "Tên danh mục")
    private String name;

    @Schema(description = "Loại danh mục")
    private String type;

    @Schema(description = "Trạng thái danh mục")
    private Integer status;

    public static BaseCategory of(Category category) {
        return BaseCategory.builder()
                .id(category.getId())
                .code(category.getCode())
                .name(category.getName())
                .type(category.getType())
                .status(category.getStatus())
                .build();
    }

}
