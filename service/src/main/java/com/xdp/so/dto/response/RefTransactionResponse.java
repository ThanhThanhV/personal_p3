package com.xdp.so.dto.response;

import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.md.sdk.dto.WarehouseDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Phản hồi thông tin dữ liệu tham chiếu chung dùng trong xử lý transaction")
public class RefTransactionResponse<H extends BaseTransactionDTO> {

    @Builder.Default
    @Schema(description = "Map chứa thông tin lỗi/cảnh báo theo từng dòng")
    Map<Long, List<InfoMessageDTO>> infoMessages = new ConcurrentHashMap<>();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu nhà máy/xưởng")
    Map<String, SiteDTO> siteDTOMap = Collections.emptyMap();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu hàng hóa")
    Map<String, ItemDTO> itemDTOMap = Collections.emptyMap();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu kho hàng")
    Map<String, WarehouseDTO> warehouseDTOMap = Collections.emptyMap();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu đơn bán hàng")
    Map<String, SoHeaderDTO> soHeaderDTOMap = new ConcurrentHashMap<>();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu dòng đơn bán hàng")
    Map<Long, SoTransactionDTO> soTransactionDTOMap = new ConcurrentHashMap<>();

    @Builder.Default
    @Schema(description = "Map dữ liệu tham chiếu các dòng giao dịch hiện tại")
    Map<Long, H> transactionDTOMap = new ConcurrentHashMap<>();

    @Builder.Default
    @Schema(description = "Danh sách ID dòng cần xóa")
    Set<Long> deleteIds = ConcurrentHashMap.newKeySet();

    @Builder.Default
    @Schema(description = "Danh sách ID dòng giao dịch cần xóa")
    Set<Long> deleteTransactionIds = ConcurrentHashMap.newKeySet();

}
