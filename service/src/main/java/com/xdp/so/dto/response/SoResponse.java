package com.xdp.so.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.SoHeaderDTO;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoResponse {

    SoHeaderDTO header;

    InfoResponse transaction;

}
