package com.xdp.so.dto.response;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** Schema cụ thể của envelope chuẩn; không tạo cấu trúc JSON khác với ResponseUtils. */
@Schema(description = "Kết quả kiểm tra DO–GI; không ghi usage hoặc giữ hàng. "
        + "data chứa các cặp đã chuẩn hóa về đơn vị DO và đơn vị gốc của hàng hóa.")
public class DoGiUsageValidationResponse extends BaseResponse<List<RefUsageSoDTO>> {

    @Override
    @Schema(description = "Mã kết quả theo BaseResponse; phải kiểm tra success trước khi dùng data")
    public String getCode() {
        return super.getCode();
    }

    @Override
    @Schema(description = "Tiêu đề kết quả theo ngôn ngữ yêu cầu")
    public String getTitle() {
        return super.getTitle();
    }

    @Override
    @Schema(description = "Thông báo kết quả; lỗi nghiệp vụ mô tả hàng hóa và chứng từ liên quan")
    public String getMessage() {
        return super.getMessage();
    }

    @Override
    @Schema(description = "true khi kiểm tra toàn bộ batch thành công", example = "true")
    public boolean isSuccess() {
        return super.isSuccess();
    }

    @Override
    @ArraySchema(schema = @Schema(implementation = RefUsageSoDTO.class),
            arraySchema = @Schema(description = "Snapshot dùng cho record; "
                    + "giữ cả baseQuantity/baseUnit để bù rollback"))
    public List<RefUsageSoDTO> getData() {
        return super.getData();
    }
}
