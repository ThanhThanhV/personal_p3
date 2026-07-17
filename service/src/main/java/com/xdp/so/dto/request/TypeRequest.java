package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.so.utils.ApplicationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Yêu cầu cấu hình loại chứng từ đơn hàng (SO Type / DO Type)")
public class TypeRequest {

    @Schema(description = "ID cấu hình loại chứng từ")
    private Long id;

    @Schema(description = "Tên cấu hình")
    private String name;

    @Schema(description = "Mã cấu hình")
    private String code;

    @Schema(description = "Thời gian chờ hủy đơn (ngày)")
    private Long cancelDay;

    @Schema(description = "Dữ liệu đa ngôn ngữ")
    private Map<String, Object> locale;

    @Schema(description = "Mô tả cấu hình")
    private String description;

    @Schema(description = "Mã loại giao dịch tài chính (MD transType)")
    private String transType;

    @Builder.Default
    @Schema(description = "Có bật kiểm tra tồn kho không")
    private Boolean stockCheckEnabled = false;

    @Builder.Default
    @Schema(description = "Hành vi khi kiểm tra tồn kho thất bại (WARNING / BLOCK)")
    private String stockCheckAction = ApplicationConstants.StockCheckAction.WARNING.name();

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động")
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

    @Schema(description = "Dữ liệu cấu hình mở rộng khác")
    Map<String, Object> extData;

    public Map<String, Object> getExtData() {
        if (extData == null) {
            extData = new HashMap<>();
        }
        return extData;
    }

}
