package com.xdp.condition.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionRuleDTO {
    private Long id;
    private Long companyId;
    private String code;
    private String name;
    private Map<String, Object> configs;
    private Date fromDate;
    private Date toDate;
    private Integer basePriority;
    //    private String discountScope; // period, fix
//    private String discountType;
//    private BigDecimal discountValue;
    private String description;
    private Integer status;
    private Date createDate;
    private String createBy;
    private Date modifiedDate;
    private String updateBy;
    private int score;
    private String tag;

    public PromotionRuleDTO(Long id, String code, String name, Date fromDate, Date toDate, String description, Integer status, Date createDate,
                            String createBy, Date modifiedDate, String updateBy) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.fromDate = fromDate;
        this.toDate = toDate;
//        this.discountType = discountType;
//        this.discountValue = discountValue;
        this.description = description;
        this.status = status;
        this.createDate = createDate;
        this.createBy = createBy;
        this.modifiedDate = modifiedDate;
        this.updateBy = updateBy;
    }
}

