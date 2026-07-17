package com.xdp.scm_so.sdk.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;
import java.util.Map;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu tính toán khuyến mãi cho đơn hàng")
public class PromotionRulePricingRequest {

    @Schema(description = "ID đơn bán hàng")
    private Long saleOrderId;

    @Schema(description = "Danh sách mã hàng hóa")
    private List<String> itemCodes;

    @Schema(description = "Dữ liệu cấu hình đi kèm")
    private Map<String, Object> data;

    @Schema(description = "Đơn vị tiền tệ")
    private String currency;

    @Schema(description = "Danh sách ID quy tắc khuyến mãi áp dụng")
    private List<Long> promotionRuleIds;

}
