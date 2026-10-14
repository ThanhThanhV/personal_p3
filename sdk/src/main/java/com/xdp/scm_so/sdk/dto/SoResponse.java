package com.xdp.scm_so.sdk.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Kết quả lưu SO — cùng cấu trúc JSON với response của {@code POST /so-header/create}.
 * <ul>
 *   <li>Thành công: {@code header} có dữ liệu, {@code item.error = false}.</li>
 *   <li>Lỗi dòng hàng: {@code header = null}, {@code item.infoMessages} chứa lỗi theo từng dòng.</li>
 *   <li>Hạn mức tín dụng: {@code creditCheckStatus = WARNING} (chưa lưu, gửi lại với confirmCreditOverLimit=true)
 *       hoặc {@code BLOCK} (bị chặn, xem {@code blockReason}).</li>
 * </ul>
 */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phản hồi khi lưu đơn bán hàng (SDK)")
public class SoResponse {

    @Schema(description = "Thông tin Header đã lưu")
    SoHeaderDTO header;

    @Schema(description = "Kết quả xử lý dòng hàng hóa")
    Info item;

    @Schema(description = "Trạng thái kiểm tra tín dụng (WARNING / BLOCK)")
    String creditCheckStatus;

    @Schema(description = "Giá trị đơn hàng quy đổi")
    BigDecimal convertedValue;

    @Schema(description = "Hạn mức tín dụng còn lại")
    BigDecimal remainingCredit;

    @Schema(description = "Số tiền vượt hạn mức")
    BigDecimal overLimitAmount;

    @Schema(description = "Đơn vị tiền tệ của hạn mức")
    String creditLimitCurrency;

    @Schema(description = "Lý do chặn đơn hàng (chỉ có khi BLOCK)")
    String blockReason;

    /** SO đã được lưu thành công. */
    @JsonIgnore
    public boolean isSuccess() {
        return header != null && creditCheckStatus == null && (item == null || !item.isError());
    }

    @Setter
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class Info {

        @Schema(description = "Có lỗi ở dòng hàng hóa")
        boolean error;

        @Schema(description = "Lỗi theo từng dòng: key = id dòng, value = [{field, message}]")
        Map<Long, List<Map<String, Object>>> infoMessages;
    }
}
