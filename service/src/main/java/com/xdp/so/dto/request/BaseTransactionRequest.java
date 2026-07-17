package com.xdp.so.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Yêu cầu chi tiết dòng giao dịch")
public class BaseTransactionRequest {

    @Schema(description = "Loại yêu cầu (HEADER / TRANSACTION)")
    String type;

    @Schema(description = "ID của Header hoặc Transaction tương ứng")
    Long id;

}
