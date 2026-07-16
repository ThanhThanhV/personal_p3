package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin sử dụng tham chiếu chéo số lượng (SDK)")
public class RefUsageSoDTO extends XDPBaseDTO {

    @Schema(description = "Loại nguồn tham chiếu (ví dụ: SO)")
    String sourceType;

    @Schema(description = "Mã chứng từ nguồn")
    String sourceCode;

    @Schema(description = "ID dòng giao dịch nguồn")
    Long sourceTransId;

    @Schema(description = "Loại đích tham chiếu (ví dụ: DO)")
    String targetType;

    @Schema(description = "Mã chứng từ đích")
    String targetCode;

    @Schema(description = "ID dòng giao dịch đích")
    Long targetTransId;

    @Schema(description = "ID hàng hóa của đích")
    Long targetItemId;

    @Schema(description = "Mã hàng hóa của đích")
    String targetItemCode;

    @Schema(description = "Số lượng tham chiếu sử dụng")
    BigDecimal quantity;

    @Schema(description = "Số lượng còn lại")
    BigDecimal remainQuantity;

    @Schema(description = "Đơn vị tính")
    String unit;

    @Schema(description = "Số lượng quy đổi theo đơn vị cơ sở")
    BigDecimal baseQuantity;

    @Schema(description = "Đơn vị tính cơ sở")
    String baseUnit;

    public String buildUsageKey() {
        return String.join(
                "#",
                this.sourceType,
                this.sourceCode,
                String.valueOf(this.sourceTransId),
                this.targetType,
                this.targetCode,
                String.valueOf(this.targetTransId)
        );
    }

    public String buildUsedSourceKey() {
        return String.join(
                "#",
                this.sourceType,
                this.sourceCode,
                String.valueOf(this.sourceTransId),
                this.targetType
        );
    }

}
