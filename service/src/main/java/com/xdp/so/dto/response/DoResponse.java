package com.xdp.so.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.DoHeaderDTO;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoResponse extends BaseResponse<DoHeaderDTO, InfoResponse> {

}