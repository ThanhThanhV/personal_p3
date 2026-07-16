package com.xdp.so.dto.request;

import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Yêu cầu cập nhật/kiểm tra tham chiếu chéo số lượng giữa các giao dịch")
public class RefUsageRequest<H extends BaseTransactionDTO, Z extends BaseTransactionDTO> {

    @Builder.Default
    @Schema(description = "Hiển thị thông báo lỗi chi tiết")
    boolean showError = false;

    @Schema(description = "Loại yêu cầu tham chiếu")
    String type;

    @Schema(description = "Loại chứng từ nguồn (ví dụ: SO)")
    String sourceType;

    @Schema(description = "Mã chứng từ nguồn")
    String sourceCode;

    @Builder.Default
    @Schema(description = "Tập hợp ID các dòng giao dịch nguồn")
    Set<Long> sourceTransIds = new HashSet<>();

    @Builder.Default
    @Schema(description = "Danh sách chi tiết các dòng giao dịch nguồn")
    List<H> sourceTransactions = new ArrayList<>();

    @Schema(description = "Loại chứng từ đích (ví dụ: DO)")
    String targetType;

    @Schema(description = "Mã chứng từ đích")
    String targetCode;

    @Builder.Default
    @Schema(description = "Tập hợp ID các dòng giao dịch đích")
    Set<Long> targetTransIds = new HashSet<>();

    @Builder.Default
    @Schema(description = "Danh sách chi tiết các dòng giao dịch đích")
    List<Z> targetTransactions = new ArrayList<>();

}
