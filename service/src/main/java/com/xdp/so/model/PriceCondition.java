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
//        @Index(name = "idx_condition_active_time", columnList = "status, validFrom, validTo,companyId")
//})
//public class PriceCondition extends BaseEntity<Long> {
//    @Id
//    private Long id;
//    private Long companyId;
//    private String code;
//    private String name;
//    private String conditionType;
//    private String conditionCode;
//    private String scope;
////    private Integer priority;
//    @Temporal(TemporalType.TIMESTAMP)
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
//    private Date validFrom;
//    @Temporal(TemporalType.TIMESTAMP)
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
//    private Date validTo;
//    private Integer status;
//}
