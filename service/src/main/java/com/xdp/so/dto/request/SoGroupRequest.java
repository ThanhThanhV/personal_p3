package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Yêu cầu cấu hình nhóm bán hàng")
public class SoGroupRequest {

    @Schema(description = "ID nhóm bán hàng")
    private Long id;

    @Schema(description = "ID nhóm cha")
    private Long parentId;

    @Schema(description = "Tên nhóm bán hàng")
    private String name;

    @Schema(description = "Mã nhóm bán hàng")
    private String code;

    @Schema(description = "Loại nhóm")
    private String type;

    @Schema(description = "Dữ liệu đa ngôn ngữ")
    private Map<String, Object> locale;

    @Schema(description = "Mô tả nhóm")
    private String description;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động")
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

    @Schema(description = "Danh sách ID tổ chức con trực thuộc")
    private List<Long> orgs;

    @Schema(description = "Cấu hình phân quyền liên quan")
    private Map<String, List<String>> involves;

    @Builder.Default
    @Schema(description = "Quyền truy cập mặc định")
    private String permission = ApplicationConstants.Permission.READ_ONLY.name();

}
