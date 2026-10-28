package com.xdp.so.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;

import java.time.Instant;
import java.util.Set;

/**
 * Bộ lọc Báo cáo thực hiện đơn bán hàng. Set rỗng/null = không lọc.
 */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Bộ lọc Báo cáo thực hiện đơn bán hàng")
public class SoExecutionReportSearch {

    public static final String PROGRESS_NOT_ISSUED = "NOT_ISSUED";
    public static final String PROGRESS_PARTIAL = "PARTIAL";
    public static final String PROGRESS_COMPLETED = "COMPLETED";

    @Schema(description = "Ngày đặt hàng (Ngày chứng từ SO) từ")
    Instant fromDate;

    @Schema(description = "Ngày đặt hàng (Ngày chứng từ SO) đến")
    Instant toDate;

    @Schema(description = "ID kho")
    Set<Long> warehouseIds;

    @Schema(description = "Loại đơn bán hàng (so_header.type)")
    Set<String> types;

    @Schema(description = "Mã khách hàng")
    Set<String> customerCodes;

    @Schema(description = "Loại tiền")
    Set<String> currencies;

    @Schema(description = "Tiến độ: NOT_ISSUED (chưa xuất) / PARTIAL (xuất một phần) / COMPLETED (đã xuất đủ)")
    Set<String> progresses;

    @Schema(description = "ID hàng hoá vật tư")
    Set<Long> itemIds;

    public static Set<String> orDefaultString(Set<String> values) {
        return ObjectUtils.isEmpty(values) ? Set.of("#") : values;
    }

    public static Set<Long> orDefaultLong(Set<Long> values) {
        return ObjectUtils.isEmpty(values) ? Set.of(-1L) : values;
    }
}
