package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

// payload cho SharedSoTransactionAPI.searchForRefPO.
// Chỉ cần 4 field khớp với BasicSearch phía service (các field khác BasicSearch dùng default nếu bỏ trống).
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Tham số tìm dòng SO theo item, dùng cho field Đơn bán hàng bên PO")
public class SoTransactionRefPOSearch {

    @Schema(description = "ID hàng hóa")
    Long itemId;

    @Schema(description = "Mã hàng hóa")
    String itemCode;

    @Builder.Default
    @Schema(description = "Chỉ lấy dòng còn số lượng > 0")
    boolean remainingStock = true;

    @Builder.Default
    @Schema(description = "Trạng thái dòng SO, -1 = tất cả")
    Integer status = -1;

}
