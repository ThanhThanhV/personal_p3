package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Tham số tìm kiếm nâng cao đơn bán hàng")
public class SoHeaderSearch {

    @Builder.Default
    @Schema(description = "Từ khóa tìm kiếm")
    String keyword = "#";

    @Builder.Default
    @Schema(description = "Danh sách mã giao dịch")
    Set<String> transCodes = Set.of("#");

    @Schema(description = "Tìm kiếm chứng từ từ ngày")
    Instant fromDate;

    @Schema(description = "Tìm kiếm chứng từ đến ngày")
    Instant toDate;

    @Schema(description = "Giao hàng từ ngày")
    Instant fromShippingDate;

    @Schema(description = "Giao hàng đến ngày")
    Instant toShippingDate;

    @Builder.Default
    @Schema(description = "Tổng giá trị từ...")
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    @Schema(description = "Tổng giá trị đến...")
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    @Schema(description = "Danh sách người tạo")
    Set<String> creators = Set.of("#");

    @Builder.Default
    @Schema(description = "Danh sách trạng thái lọc")
    Set<Integer> statuses = Set.of(-1);

    @Builder.Default
    @Schema(description = "Trạng thái công việc")
    Integer statusWork = -1;

    @Schema(description = "ID loại dòng tiền")
    Long cashflowTypeId;

}
