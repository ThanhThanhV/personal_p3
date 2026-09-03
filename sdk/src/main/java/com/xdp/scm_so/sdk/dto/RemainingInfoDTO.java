package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

// TASK-007946 — bản sao cấu trúc của com.xdp.so.dto.RemainingInfoDTO (service module, không public
// qua SDK) — khớp đúng shape thật server trả về trong SoTransactionDTO.remainingInfo.
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin số lượng còn lại của dòng giao dịch (SDK)")
public class RemainingInfoDTO {

    @Schema(description = "Tổng số lượng")
    BigDecimal totalQuantity;

    @Schema(description = "Số lượng nháp")
    BigDecimal draftQuantity;

    @Schema(description = "Số lượng đã sử dụng")
    BigDecimal usedQuantity;

    @Schema(description = "Số lượng nháp của các chứng từ khác")
    BigDecimal otherDraftQuantity;

    @Schema(description = "Số lượng đã sử dụng bởi các chứng từ khác")
    BigDecimal otherUsedQuantity;

    @Schema(description = "Số lượng còn lại khả dụng")
    BigDecimal remainingQuantity;

}
