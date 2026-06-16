package com.xdp.condition.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
public class PriceDataSourceDTO {

    @Schema(description = "Mã nguồn dữ liệu")
    private String sourceCode;

    @Schema(description = "Tên nguồn dữ liệu")
    private String sourceName;

    @Schema(description = "Cấu hình nguồn dữ liệu (JSON)")
    private String config;

    @Schema(description = "Trạng thái (1: hoạt động, 0: ngừng hoạt động)")
    private Integer status;

    @Schema(description = "Ghi chú")
    private String description;

    @Schema(description = "Danh sách trường dữ liệu")
    private List<PriceDataSourceFieldDTO> fields;
}
