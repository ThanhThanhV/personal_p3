package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_so.sdk.dto.XDPBaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PROTECTED)
@Schema(description = "Yêu cầu cơ bản bao gồm thông tin Header và dòng giao dịch")
public class BaseRequest<H extends XDPBaseDTO, B extends BaseTransactionDTO> {

    @Schema(description = "Thông tin Header chung")
    H header;

    @Schema(description = "Thông tin các dòng hàng hóa chi tiết")
    TransactionRequest<B> item;

}
