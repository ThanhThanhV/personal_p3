package com.xdp.scm_so.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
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
    private Date fromDate;
    private Date toDate;
    private Date createDate;
    private Date modifiedDate;
    private Long version;
    private Integer status;
    private Long companyId;
    private String createBy;
    private String updateBy;
    private List<PromotionRulePricingDTO> promotionRules;

    private ItemPriceDTO(Long id,String itemCode,String currency,BigDecimal price,Date fromDate,Date toDate){
        this.id = id;
        this.itemCode = itemCode;
        this.currency = currency;
        this.price = price;
        this.toDate = toDate;
        this.fromDate = fromDate;
    }
}
