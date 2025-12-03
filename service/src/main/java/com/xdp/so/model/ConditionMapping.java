//package com.xdp.so.model;
//
//import com.fasterxml.jackson.annotation.JsonFormat;
//import com.xdp.lib.models.BaseEntity;
//import jakarta.persistence.*;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.EqualsAndHashCode;
//import lombok.NoArgsConstructor;
//import lombok.experimental.SuperBuilder;
//
//import java.util.Date;
//
//@EqualsAndHashCode(callSuper = false)
//@Entity
//@Data
//@AllArgsConstructor
//@NoArgsConstructor
//@SuperBuilder
//@Table(indexes = {
//        @Index(name = "idx_cond_mapping_type_target", columnList = "targetType, targetCode, companyId"),
//        @Index(name = "idx_cond_mapping_active", columnList = "status, validFrom, validTo")
//})
//public class ConditionMapping extends BaseEntity<Long> {
//    @Id
//    private Long id;
//    private Long companyId;
//    private String conditionType;
//    private String conditionCode;
//    private String targetType;
//    private String targetCode;
//    @Temporal(TemporalType.TIMESTAMP)
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
//    private Date validFrom;
//    @Temporal(TemporalType.TIMESTAMP)
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
//    private Date validTo;
//    private Integer status;
//}
