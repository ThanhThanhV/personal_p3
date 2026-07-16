package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Yêu cầu cấu hình module kích hoạt cho công ty")
public class CompanyModuleConfigRequest {

    @NotNull
    @Schema(description = "ID công ty cần cấu hình")
    private Long companyId;

    @NotBlank
    @Schema(description = "Mã module kích hoạt")
    private String moduleCode;

}
