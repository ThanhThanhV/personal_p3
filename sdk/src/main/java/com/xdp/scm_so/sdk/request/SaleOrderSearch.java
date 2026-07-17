package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.List;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Tham số tìm kiếm đơn bán hàng cũ")
public class SaleOrderSearch {

    @Builder.Default
    @Schema(description = "Từ khóa tìm kiếm")
    String keyword = "#";

    @Builder.Default
    @Schema(description = "Danh sách loại đơn hàng")
    List<String> soTypes = List.of("#");

    @Schema(description = "Tìm từ ngày")
    Instant fromDate;

    @Schema(description = "Tìm đến ngày")
    Instant toDate;

    @Builder.Default
    @Schema(description = "Danh sách trạng thái đơn hàng cần lọc")
    List<Integer> statuses = List.of(-1);

    @Builder.Default
    @Schema(description = "Trạng thái xử lý công việc")
    Integer statusWork = -1;

}
