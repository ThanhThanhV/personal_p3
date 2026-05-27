package com.xdp.condition.sdk.dto.import_data.base;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin lỗi validate/import")
public class InfoMessageDTO {

    @Schema(description = "Tên field lỗi", example = "priceValue")
    String field;

    @Schema(description = "Thông báo lỗi", example = "Giá trị giá không được để trống")
    String message;

    @Schema(description = "Giá trị hiện tại của field")
    Object value;

    @Schema(description = "Mã lỗi", example = "price_value_required")
    String code;

    public static InfoMessageDTO of(
            String field,
            String message
    ) {
        return InfoMessageDTO.builder()
                .field(field)
                .message(message)
                .build();
    }

    public static InfoMessageDTO of(
            String field,
            String message,
            Object value
    ) {
        return InfoMessageDTO.builder()
                .field(field)
                .message(message)
                .value(value)
                .build();
    }

    public static InfoMessageDTO of(
            String field,
            String code,
            String message,
            Object value
    ) {
        return InfoMessageDTO.builder()
                .field(field)
                .code(code)
                .message(message)
                .value(value)
                .build();
    }

}