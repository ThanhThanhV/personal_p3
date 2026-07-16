package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin hàng hóa cơ bản trong yêu cầu")
public class ItemDTO {

    @Schema(description = "Mã hàng hóa")
    private String itemCode;

    @Schema(description = "Nhóm hàng hóa")
    private String itemGroup;

}
