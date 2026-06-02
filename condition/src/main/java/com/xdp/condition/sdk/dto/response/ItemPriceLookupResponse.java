package com.xdp.condition.sdk.dto.response;

import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.utils.ConditionConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemPriceLookupResponse {

    @Schema(
            description = "Id bản ghi giá hàng hóa trong item_price",
            example = "1001"
    )
    Long itemPriceId;

    @Schema(
            description = "Id hàng hóa",
            example = "2001"
    )
    Long itemId;

    @Schema(
            description = "Mã hàng hóa",
            example = "IP_ZIMJI_001"
    )
    String itemCode;

    @Schema(
            description = "Mã tiền tệ",
            example = "VND"
    )
    String currency;

    @Schema(
            description = """
                    Loại giá lấy được từ item_price.
                    
                    FIX    : Giá cố định
                    PERIOD : Giá theo thời gian
                    ORIGINAL_PRICE : Giá truyền trực tiếp từ request
                    """,
            example = "PERIOD"
    )
    String type;

    @Schema(
            description = "Giá gốc lấy được",
            example = "50000"
    )
    BigDecimal price;

    @Schema(
            description = "Ngày hiệu lực từ",
            example = "2026-06-01T00:00:00+07:00"
    )
    Instant fromDate;

    @Schema(
            description = "Ngày hiệu lực đến",
            example = "2026-06-30T23:59:59+07:00"
    )
    Instant toDate;

    @Schema(
            description = """
                    Trạng thái tìm thấy giá.
                    
                    true  : Tìm thấy giá
                    false : Không tìm thấy giá
                    """,
            example = "true"
    )
    Boolean priceFound;

    @Schema(
            description = """
                    Nguồn lấy giá.
                    
                    ORIGINAL_PRICE       : Giá truyền trực tiếp từ request
                    ITEM_PRICE_PERIOD    : Giá theo thời gian trong item_price
                    ITEM_PRICE_FIX       : Giá cố định trong item_price
                    ITEM_PRICE_NOT_FOUND : Không tìm thấy giá
                    """,
            example = "ITEM_PRICE_PERIOD"
    )
    String priceSource;

    public static ItemPriceLookupResponse of(ItemPrice entity) {
        if (entity == null) {
            return notFound(null);
        }

        return ItemPriceLookupResponse.builder()
                .itemPriceId(entity.getId())
                .itemId(entity.getItemId())
                .itemCode(entity.getItemCode())
                .currency(entity.getCurrency())
                .type(entity.getType())
                .price(entity.getPrice())
                .fromDate(entity.getFromDate())
                .toDate(entity.getToDate())
                .priceFound(true)
                .priceSource(ConditionConstants.PRICE_SOURCE_ITEM_PRICE)
                .build();
    }

    public static ItemPriceLookupResponse originalPrice(RuleApplyItemRequest item) {
        return ItemPriceLookupResponse.builder()
                .itemId(item.getItemId())
                .itemCode(item.getItemCode())
                .currency(item.getCurrency())
                .price(item.getOriginalPrice())
                .type(ConditionConstants.ORIGINAL_PRICE)
                .priceFound(true)
                .priceSource(ConditionConstants.PRICE_SOURCE_ORIGINAL_PRICE)
                .build();
    }

    public static ItemPriceLookupResponse notFound(RuleApplyItemRequest item) {
        return ItemPriceLookupResponse.builder()
                .itemId(item == null ? null : item.getItemId())
                .itemCode(item == null ? null : item.getItemCode())
                .currency(item == null ? null : item.getCurrency())
                .price(BigDecimal.ZERO)
                .priceFound(false)
                .priceSource(ConditionConstants.PRICE_SOURCE_ITEM_PRICE_NOT_FOUND)
                .build();
    }

}