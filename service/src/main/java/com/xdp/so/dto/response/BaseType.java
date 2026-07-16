package com.xdp.so.dto.response;

import com.xdp.so.model.SoType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin cấu hình cơ bản loại chứng từ")
public class BaseType implements Serializable {

    @Schema(description = "ID loại chứng từ")
    private Long id;

    @Schema(description = "Mã loại chứng từ")
    private String code;

    @Schema(description = "Tên loại chứng từ")
    private String name;

    @Schema(description = "Mô tả cấu hình")
    private String description;

    @Schema(description = "Trạng thái cấu hình")
    private Integer status;

    @Schema(description = "Dữ liệu cấu hình mở rộng khác")
    private Map<String, Object> extData;

    public static BaseType of(SoType type) {
        return BaseType.builder()
                .id(type.getId())
                .code(type.getCode())
                .name(type.getName())
                .description(type.getDescription())
                .status(type.getStatus())
                .build();
    }

    public static BaseType of(SoType type, Map<String, Object> extData) {
        BaseType bt = of(type);
        bt.setExtData(extData.isEmpty() ? null : extData);
        return bt;
    }

}
