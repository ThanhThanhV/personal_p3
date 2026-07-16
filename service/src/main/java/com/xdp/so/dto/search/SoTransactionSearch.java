package com.xdp.so.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Schema(description = "Tham số tìm kiếm dòng đơn bán hàng")
public class SoTransactionSearch extends BasicSearch {

    @Schema(description = "ID đơn bán hàng")
    Long soHeaderId;

}
