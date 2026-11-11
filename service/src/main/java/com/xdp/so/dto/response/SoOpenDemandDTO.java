package com.xdp.so.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;

/** Một dòng SO còn phải giao: SL dòng − SL đã xuất kho (GI) qua các DO của dòng đó, quy về đơn vị dòng SO. */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Nhu cầu SO còn phải giao")
public class SoOpenDemandDTO {
    @Schema(description = "ID dòng SO")
    Long soTransactionId;
    @Schema(description = "ID SO")
    Long soHeaderId;
    @Schema(description = "Mã SO")
    String soHeaderCode;
    @Schema(description = "ID hàng hóa")
    Long itemId;
    @Schema(description = "Mã hàng hóa")
    String itemCode;
    @Schema(description = "Tên hàng hóa")
    String itemName;
    @Schema(description = "ID nhà máy")
    Long siteId;
    @Schema(description = "ID kho")
    Long warehouseId;
    @Schema(description = "Đơn vị dòng SO")
    String unit;
    @Schema(description = "Ngày giao: ngày giao đầu dòng, không có thì ngày giao cuối dòng, ngày giao của SO, ngày chứng từ")
    Instant deliveryDate;
    @Schema(description = "SL dòng SO")
    BigDecimal quantity;
    @Schema(description = "SL đã lập lệnh giao (DO) - tham khảo")
    BigDecimal deliveryOrderedQty;
    @Schema(description = "SL đã xuất kho giao hàng (GI qua DO), đơn vị dòng SO")
    BigDecimal deliveredQty;
    @Schema(description = "SL còn phải giao = quantity − deliveredQty (>= 0)")
    BigDecimal openQty;
}
