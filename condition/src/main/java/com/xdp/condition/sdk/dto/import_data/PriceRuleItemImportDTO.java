package com.xdp.condition.sdk.dto.import_data;

import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.model.PriceRuleItem;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload import dòng bảng giá")
public class PriceRuleItemImportDTO {

    @Schema(description = "Id bảng giá. Có thể truyền qua path nên field này có thể null", example = "1001")
    Long priceRuleId;

    @Schema(description = "Phạm vi áp dụng", example = "ITEM", allowableValues = {"ALL", "ITEM_GROUP", "ITEM"})
    String applyType;

    @Schema(description = "Mã nhóm hàng nếu applyType = ITEM_GROUP", example = "FOOD")
    String itemGroup;

    @Schema(description = "Id hàng hóa/giá hàng hóa nếu applyType = ITEM", example = "999")
    Long itemPriceId;

    @Schema(description = "Loại giá", example = "FIX_PRICE", allowableValues = {"FIX_PRICE", "PRICE_LIST", "FORMULA"})
    String priceType;

    @Schema(description = "Giá trị giá", example = "150000")
    BigDecimal priceValue;

    @Schema(description = "Độ ưu tiên", example = "0")
    Integer priority;

    @Schema(description = "Mô tả", example = "Import giá Coca")
    String description;

    @Schema(description = "Cấu hình mở rộng")
    Map<String, Object> configs;

    @ArraySchema(schema = @Schema(description = "Danh sách điều kiện bậc thang"))
    List<RuleItemTransactionConditionDTO> transactionConditions;

    public PriceRuleItem toEntity() {
        return PriceRuleItem.builder()
                .priceRuleId(priceRuleId)
                .applyType(applyType)
                .itemGroup(itemGroup)
                .itemPriceId(itemPriceId)
                .priceType(priceType)
                .priceValue(priceValue)
                .priority(priority)
                .description(description)
                .configs(configs)
                .build();
    }

}