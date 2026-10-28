package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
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

    @Schema(description = "Loại nguồn; API inventory/* bắt buộc DO. Luồng tham chiếu khác có thể dùng SO",
            example = "DO")
    String sourceType;

    @Schema(description = "Mã header nguồn, phải khớp dòng sourceTransId trong cùng company", example = "DO-001")
    String sourceCode;

    @Schema(description = "ID dòng nguồn tại service sở hữu DO (không phải ID dòng GI)", example = "698983343651841")
    Long sourceTransId;

    @Schema(description = "Loại đích; API inventory/* bắt buộc INV-GI", example = "INV-GI")
    String targetType;

    @Schema(description = "Mã phiếu GI tại Kho; cùng targetTransId định danh duy nhất dòng sử dụng", example = "GI-001")
    String targetCode;

    @Schema(description = "ID dòng GI tại Kho; cùng cặp DO/DO line/GI code tạo business key chống ghi lặp",
            example = "800001")
    Long targetTransId;

    @Schema(description = "ID hàng hóa legacy; không dùng để so khớp liên service, ưu tiên targetItemCode")
    Long targetItemId;

    @Schema(description = "Mã hàng hóa GI, bắt buộc ở API inventory/* và phải trùng mã hàng DO", example = "HH-001")
    String targetItemCode;

    @Schema(description = "Lượng dương theo unit đầu vào; validate trả quantity theo đơn vị DO. Record nhận lượng"
            + " tuyệt đối, không phải delta", example = "10")
    BigDecimal quantity;

    @Schema(description = "API inventory/validate: số dư nguồn theo baseUnit trước nhu cầu batch hiện tại; "
            + "không phải lượng còn sau khi trừ quantity của batch")
    BigDecimal remainQuantity;

    @Schema(description = "Đơn vị của quantity; validate chuẩn hóa về đơn vị DO", example = "PCS")
    String unit;

    @Schema(description = "Lượng theo đơn vị gốc do server tính; bắt buộc giữ nguyên snapshot khi release bù "
            + "rollback", example = "10")
    BigDecimal baseQuantity;

    @Schema(description = "Đơn vị gốc của hàng hóa do server xác định; release phải khớp snapshot đã ghi",
            example = "PCS")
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
