package com.xdp.scm_so.sdk.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Payload lưu SO cho các phân hệ khác — cùng cấu trúc JSON với {@code POST /so-header/create}.
 */
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Yêu cầu lưu đơn bán hàng (SDK)")
public class SoRequest {

    @Schema(description = "Thông tin Header chung")
    SoHeaderDTO header;

    @Schema(description = "Thông tin các dòng hàng hóa chi tiết")
    @Builder.Default
    Item item = new Item();

    @Schema(description = "Xác nhận vượt hạn mức tín dụng khi lưu đơn")
    boolean confirmCreditOverLimit;

    @Schema(description = "Hệ thống nguồn tạo đơn (VD: CRM)")
    String sourceSystem;

    @Setter
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    @FieldDefaults(level = AccessLevel.PRIVATE)
    @Schema(description = "Danh sách dòng hàng hóa (tương ứng TransactionRequest bên scm-inv-sdk)")
    public static class Item {

        @Schema(description = "Trả lỗi chi tiết theo từng dòng")
        @Builder.Default
        boolean showError = true;

        @Schema(description = "Danh sách ID dòng cần xoá")
        @Builder.Default
        Set<Long> deleteIds = new HashSet<>();

        @Schema(description = "Danh sách dòng hàng hóa")
        @Builder.Default
        List<SoTransactionDTO> transactions = new ArrayList<>();
    }
}
