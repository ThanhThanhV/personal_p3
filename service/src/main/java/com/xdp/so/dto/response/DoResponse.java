package com.xdp.so.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.DoHeaderDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phản hồi thông tin khi lưu lệnh giao hàng")
public class DoResponse extends BaseResponse<DoHeaderDTO, InfoResponse> {

}