package com.xdp.condition.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PROTECTED)
@Schema(description = "Base rule line")
public abstract class BaseRuleLineDTO {

    @Schema(description = "Id")
    Long id;

    @Schema(
            description = "Phạm vi áp dụng",
            allowableValues = {
                    "ALL",
                    "ITEM_GROUP",
                    "ITEM"
            }
    )
    String applyType;

    @Schema(description = "Id hàng hóa")
    Long itemId;

    @Schema(description = "Mã hàng hóa")
    String itemCode;

    @Schema(description = "Mã nhóm hàng")
    String itemGroupCode;

    @Schema(
            description = "Loại điều kiện bậc thang",
            allowableValues = {
                    "quantity",
                    "amount"
            }
    )
    String transactionConditionType;

    @Schema(description = "Độ ưu tiên")
    Integer priority;

    @Schema(description = "Mô tả")
    String description;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

}