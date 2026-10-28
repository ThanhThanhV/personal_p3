package com.xdp.so.dto.response;

import com.xdp.lib.dto.BaseResponse;
import com.xdp.so.dto.DoTransactionDTO;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** Schema của envelope hiện hữu; controller vẫn trả ResponseUtils, không thay cấu trúc JSON của API. */
@Schema(description = "Snapshot dòng DO đã duyệt còn lượng dùng cho Kho. Chỉ đọc nguồn, chưa giữ hàng hoặc ghi usage.")
public class DoInventoryReferenceResponse extends BaseResponse<List<DoTransactionDTO>> {
    @Override
    @Schema(description = "Mã kết quả envelope; 0 khi đọc thành công", example = "0")
    public String getCode() {
        return super.getCode();
    }

    @Override
    @Schema(description = "Tiêu đề thông báo theo ngôn ngữ yêu cầu")
    public String getTitle() {
        return super.getTitle();
    }

    @Override
    @Schema(description = "Thông báo đọc nguồn; lỗi nghiệp vụ phải dừng thao tác kéo")
    public String getMessage() {
        return super.getMessage();
    }

    @Override
    @Schema(description = "true khi API lấy snapshot thành công, chưa xác nhận tồn Kho", example = "true")
    public boolean isSuccess() {
        return super.isSuccess();
    }

    @Override
    @ArraySchema(schema = @Schema(implementation = DoTransactionDTO.class),
            arraySchema = @Schema(description = "Dòng DO được loại trùng; quantity và remainingInfo theo đơn vị DO. "
                    + "Phải kiểm lại lượng/tồn khi lưu, gửi duyệt và ghi sổ GI."))
    public List<DoTransactionDTO> getData() {
        return super.getData();
    }
}
