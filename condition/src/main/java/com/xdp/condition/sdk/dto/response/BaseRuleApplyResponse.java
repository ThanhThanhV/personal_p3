package com.xdp.condition.sdk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Base kết quả apply rule")
public class BaseRuleApplyResponse {

    @Schema(description = "Id hàng hóa", example = "10")
    Long itemId;

    @Schema(description = "Mã hàng hóa", example = "KEO_DUA")
    String itemCode;

    @Schema(description = "Mã nhóm hàng", example = "CANDY")
    String itemGroupCode;

    @Schema(description = "Số lượng", example = "20")
    BigDecimal quantity;

    @Schema(description = "Reset lại Rule để cho FE xóa đi khi Hàng hóa không match được")
    @Builder.Default
    Boolean resetRule = false;

}
