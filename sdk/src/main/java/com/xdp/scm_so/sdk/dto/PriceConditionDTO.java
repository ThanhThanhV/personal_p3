package com.xdp.scm_so.sdk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceConditionDTO {
    private Long id;
    private Long companyId;
    private String code;
    private String name;
    private Map<String, Object> config;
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

    public PriceConditionDTO(Long id, String code, String name, Date fromDate, Date toDate,String description, Integer status, Date createDate,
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

