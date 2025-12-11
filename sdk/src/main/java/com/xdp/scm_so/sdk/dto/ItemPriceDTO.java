package com.xdp.scm_so.sdk.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ItemPriceDTO {
    private Long id;
    private String itemCode;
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

    private ItemPriceDTO(Long id,String itemCode,String currency,BigDecimal price){
        this.id = id;
        this.itemCode = itemCode;
        this.currency = currency;
        this.price = price;
    }
}
