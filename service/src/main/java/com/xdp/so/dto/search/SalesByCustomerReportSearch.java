package com.xdp.so.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;

import java.time.Instant;
import java.util.Set;

/**
 * Bộ lọc Báo cáo doanh số theo khách hàng. Set rỗng/null = không lọc.
 */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Bộ lọc Báo cáo doanh số theo khách hàng")
public class SalesByCustomerReportSearch {

    @Schema(description = "Từ ngày (Ngày chứng từ SO)")
    Instant fromDate;

    @Schema(description = "Đến ngày (Ngày chứng từ SO)")
    Instant toDate;

    @Schema(description = "Mã khách hàng (so_header.customer_code)")
    Set<String> customerCodes;

    @Schema(description = "Loại tiền")
    Set<String> currencies;

    public Set<String> customerCodesOrDefault() {
        return ObjectUtils.isEmpty(customerCodes) ? Set.of("#") : customerCodes;
    }

    public Set<String> currenciesOrDefault() {
        return ObjectUtils.isEmpty(currencies) ? Set.of("#") : currencies;
    }
}
