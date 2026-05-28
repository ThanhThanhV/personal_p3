package com.xdp.scm_so.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ItemPriceDTO {
    private Long id;
    private String itemCode;
    private String itemName;
    private Long itemId;
    private String currency;
    private BigDecimal price;
    private String type;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant fromDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant toDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant createDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant modifiedDate;

    private Long version;
    private Integer status;
    private Long companyId;
    private String createBy;
    private String updateBy;
    private List<PromotionRulePricingDTO> promotionRules;

    private ItemPriceDTO(Long id, String itemCode, String currency, BigDecimal price, Instant fromDate, Instant toDate) {
        this.id = id;
        this.itemCode = itemCode;
        this.currency = currency;
        this.price = price;
        this.toDate = toDate;
        this.fromDate = fromDate;
    }

}
