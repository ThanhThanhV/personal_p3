package com.xdp.so.dto.search;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Schema(description = "Tham số tìm kiếm dòng lệnh giao hàng")
public class DoTransactionSearch extends BasicSearch {

    @Schema(description = "ID lệnh giao hàng")
    Long doHeaderId;

}
