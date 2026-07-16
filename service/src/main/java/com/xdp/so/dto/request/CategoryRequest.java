package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Yêu cầu lưu cấu trúc phân loại danh mục")
public class CategoryRequest {

    @Schema(description = "ID danh mục")
    private Long id;

    @Schema(description = "ID danh mục cha")
    private Long parentId;

    @Schema(description = "Mã danh mục cha")
    private String parentCode;

    @Schema(description = "Tên danh mục")
    private String name;

    @Schema(description = "Mã danh mục")
    private String code;

    @Schema(description = "Loại danh mục")
    private String type;

    @Schema(description = "Dữ liệu đa ngôn ngữ")
    private Map<String, Object> locale;

    @Schema(description = "Mô tả danh mục")
    private String description;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động")
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

}