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
@Schema(description = "Yêu cầu cấu hình cơ cấu tổ chức bán hàng")
public class SaleOrgRequest {

    @Schema(description = "ID cơ cấu")
    private Long id;

    @Schema(description = "ID cơ cấu cha")
    private Long parentId;

    @Schema(description = "Tên cơ cấu")
    private String name;

    @Schema(description = "Mã cơ cấu")
    private String code;

    @Schema(description = "Loại cơ cấu")
    private String type;

    @Schema(description = "Dữ liệu đa ngôn ngữ")
    private Map<String, Object> locale;

    @Schema(description = "Mô tả cơ cấu")
    private String description;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động")
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

    @Schema(description = "Danh sách ID các cơ cấu con")
    private List<Long> orgs;

}
