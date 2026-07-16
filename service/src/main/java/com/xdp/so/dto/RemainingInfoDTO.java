package com.xdp.so.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Optional;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin số lượng còn lại của dòng giao dịch")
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

    public RemainingInfoDTO(BigDecimal totalQuantity, BigDecimal draftQuantity, BigDecimal usedQuantity) {
        totalQuantity = Optional.ofNullable(totalQuantity).orElse(BigDecimal.ZERO);
        draftQuantity = Optional.ofNullable(draftQuantity).orElse(BigDecimal.ZERO);
        usedQuantity = Optional.ofNullable(usedQuantity).orElse(BigDecimal.ZERO);

        this.totalQuantity = totalQuantity;
        this.draftQuantity = draftQuantity;
        this.usedQuantity = usedQuantity;
        this.remainingQuantity = totalQuantity.subtract(draftQuantity).subtract(usedQuantity);
    }

}
