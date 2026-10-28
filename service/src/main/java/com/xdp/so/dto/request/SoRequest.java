package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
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
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Yêu cầu lưu đơn bán hàng")
public class SoRequest extends BaseRequest<SoHeaderDTO, SoTransactionDTO> {

    @Schema(description = "Xác nhận vượt hạn mức tín dụng khi lưu đơn (true khi bấm Xác nhận ở cảnh báo)")
    boolean confirmCreditOverLimit;

    @Schema(description = "Hệ thống nguồn tạo đơn (VD: CRM)")
    String sourceSystem;

}
