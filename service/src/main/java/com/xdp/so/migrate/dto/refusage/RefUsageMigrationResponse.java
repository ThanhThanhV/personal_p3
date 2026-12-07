package com.xdp.so.migrate.dto.refusage;

import com.xdp.lib.dto.BaseResponse;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Envelope chuẩn. success=true nghĩa là kiểm tra đã chạy; phải đọc data.state/errorCount "
        + "để biết có bị chặn hay đã đồng bộ.")
public class RefUsageMigrationResponse extends BaseResponse<RefUsageMigrationResult> {
    @Override
    @Schema(description = "Mã kết quả envelope, 0 khi API đã thực hiện kiểm tra", example = "0")
    public String getCode() {
        return super.getCode();
    }

    @Override
    @Schema(description = "Tiêu đề thông báo theo ngôn ngữ yêu cầu")
    public String getTitle() {
        return super.getTitle();
    }

    @Override
    @Schema(description = "Thông báo chung; lỗi từng dòng nằm tại data.errors")
    public String getMessage() {
        return super.getMessage();
    }

    @Override
    @Schema(description = "API kiểm tra đã hoàn thành; đọc data.state để biết đã sync hay bị BLOCKED",
            example = "true")
    public boolean isSuccess() {
        return super.isSuccess();
    }

    @Override
    @Schema(description = "Kết quả kiểm tra/đồng bộ có kiểu cụ thể")
    public RefUsageMigrationResult getData() {
        return super.getData();
    }
}
