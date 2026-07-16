package com.xdp.so.dto.response;

import com.xdp.so.model.SoType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phản hồi chi tiết cấu hình loại chứng từ")
public class TypeResponse {

    @Schema(description = "ID cấu hình")
    Long id;

    @Schema(description = "Mã cấu hình")
    String code;

    @Schema(description = "Tên cấu hình")
    String name;

    @Schema(description = "Mô tả cấu hình")
    String description;

    @Schema(description = "Thời gian chờ hủy đơn (ngày)")
    Long cancelDay;

    @Schema(description = "Loại giao dịch tài chính (transType)")
    String transType;

    @Schema(description = "Có bật kiểm tra tồn kho không")
    Boolean stockCheckEnabled;

    @Schema(description = "Hành vi khi kiểm tra tồn kho thất bại")
    String stockCheckAction;

    @Schema(description = "Trạng thái hoạt động")
    Integer status;

    @Schema(description = "Người tạo")
    String createBy;

    @Schema(description = "Người cập nhật")
    String updateBy;

    @Schema(description = "Ngày tạo")
    Instant createDate;

    @Schema(description = "Ngày cập nhật")
    Instant modifiedDate;

    @Schema(description = "Dữ liệu cấu hình mở rộng khác")
    Map<String, Object> extData;

    public static TypeResponse of(SoType type, Map<String, Object> extData) {
        return TypeResponse.builder()
                .id(type.getId())
                .code(type.getCode())
                .name(type.getName())
                .description(type.getDescription())
                .cancelDay(type.getCancelDay())
                .transType(type.getTransType())
                .stockCheckEnabled(type.getStockCheckEnabled())
                .stockCheckAction(type.getStockCheckAction())
                .status(type.getStatus())
                .createBy(type.getCreateBy())
                .updateBy(type.getUpdateBy())
                .createDate(type.getCreateDate())
                .modifiedDate(type.getModifiedDate())
                .extData(extData)
                .build();
    }

}
