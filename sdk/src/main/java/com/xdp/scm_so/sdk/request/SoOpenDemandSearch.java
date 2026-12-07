package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.Set;

/** Điều kiện lấy nhu cầu SO còn phải giao (dùng cho MRP). */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Điều kiện lấy nhu cầu SO còn phải giao")
public class SoOpenDemandSearch {
    @Schema(description = "Mã hàng; trống = mọi mã hàng")
    Set<String> itemCodes;

    @Schema(description = "Nhà máy; trống = mọi nhà máy")
    Set<Long> siteIds;

    @Schema(description = "Lấy dòng có ngày giao đến ngày này (gồm cả dòng quá hạn chưa giao); trống = không giới hạn")
    Instant toDeliveryDate;
}
