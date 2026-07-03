package com.xdp.condition.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
public class PriceDataSourceFieldDTO extends XDPBaseDTO {

    @Schema(description = "ID nguồn dữ liệu giá")
    private Long priceDataSourceId;

    @Schema(description = "Khóa trường")
    private String fieldKey;

    @Schema(description = "Tên trường")
    private String fieldName;

    @Schema(description = "Kiểu dữ liệu (STRING, NUMBER, DATE, BOOLEAN)")
    private String type;

    @Schema(description = "Vai trò của trường trong nguồn dữ liệu")
    private String role;

    @Schema(description = "trường cơ sở")
    private Boolean isBase;

    @Schema(description = "trường công thức")
    private Boolean isFormula;

    @Schema(description = "trường join (liên kết)")
    private Boolean isJoin;

    @Schema(description = "Thứ tự ưu tiên")
    private Integer priority;

    @Schema(description = "Trường bắt buộc nhập")
    private Boolean isRequired;
}
