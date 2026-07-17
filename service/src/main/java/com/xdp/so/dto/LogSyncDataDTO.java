package com.xdp.so.dto;

import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin nhật ký đồng bộ dữ liệu")
public class LogSyncDataDTO extends XDPBaseDTO {

    @Schema(description = "Mã chứng từ")
    String code;

    @Schema(description = "Loại chứng từ đồng bộ")
    String type;

    @Schema(description = "Ngày bắt đầu đồng bộ")
    Instant startDate;

    @Schema(description = "Ngày kết thúc đồng bộ")
    Instant endDate;

    @Schema(description = "Thời gian thực hiện đồng bộ (giây)")
    Double timeSync;

    @Schema(description = "Tên phương thức/hàm xử lý")
    String method;

    @Schema(description = "Thông báo lỗi ngắn")
    String messageError;

    @Schema(description = "Chi tiết lỗi stack trace")
    String stackTrace;

    @Schema(description = "Trạng thái đồng bộ")
    String state;

}
