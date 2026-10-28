package com.xdp.so.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;

import java.time.Instant;
import java.util.Set;

/**
 * Bộ lọc Báo cáo doanh số theo người bán hàng. Set rỗng/null = không lọc.
 */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Bộ lọc Báo cáo doanh số theo người bán hàng")
public class SalesBySalespersonReportSearch {

    @Schema(description = "Từ ngày (Ngày chứng từ SO)")
    Instant fromDate;

    @Schema(description = "Đến ngày (Ngày chứng từ SO)")
    Instant toDate;

    @Schema(description = "Nhân viên bán hàng (so_header.requester)")
    Set<String> requesters;

    @Schema(description = "Loại tiền")
    Set<String> currencies;

    public Set<String> requestersOrDefault() {
        return ObjectUtils.isEmpty(requesters) ? Set.of("#") : requesters;
    }

    public Set<String> currenciesOrDefault() {
        return ObjectUtils.isEmpty(currencies) ? Set.of("#") : currencies;
    }
}
