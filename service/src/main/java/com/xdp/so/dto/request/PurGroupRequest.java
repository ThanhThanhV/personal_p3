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
@Schema(description = "Yêu cầu lưu cấu trúc nhóm mua hàng")
public class PurGroupRequest {

    @Schema(description = "ID nhóm mua hàng")
    private Long id;

    @Schema(description = "ID nhóm cha")
    private Long parentId;

    @Schema(description = "Tên nhóm mua hàng")
    private String name;

    @Schema(description = "Mã nhóm mua hàng")
    private String code;

    @Schema(description = "Loại nhóm")
    private String type;

    @Schema(description = "Dữ liệu đa ngôn ngữ")
    private Map<String, Object> locale;

    @Schema(description = "Mô tả nhóm mua hàng")
    private String description;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động")
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

}
