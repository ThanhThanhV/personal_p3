package com.xdp.so.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phương tiện & Lái xe của lệnh xuất hàng")
public class DoTransportInfoDTO {

    @Schema(description = "ID bản ghi")
    Long id;

    @Schema(description = "ID lệnh xuất hàng")
    Long doHeaderId;

    @Schema(description = "ID lái xe (MDM driver)")
    Long driverId;

    @Schema(description = "Mã lái xe (MDM driver)")
    String driverCode;

    @Schema(description = "ID phương tiện (MDM vehicle)")
    Long vehicleId;

    @Schema(description = "Mã phương tiện (MDM vehicle)")
    String vehicleCode;
}
