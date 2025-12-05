package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Table(indexes = {
        @Index(name = "idx_cond_mapping_type_target", columnList = "priceConditionId, scope, referType, referCode, fromDate, toDate, companyId"),
//        @Index(name = "idx_cond_mapping_active", columnList = "validFrom, validTo")
})
public class PriceConditionMapping extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private Long priceConditionId;
    private String scope; // customer or item
    private String referType; // nếu scope là customer thì là customer hoặc group customer, nếu là item thì là item
    private String referCode; // customer or group customer or itemCode
    private Long referId; //
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date fromDate;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date toDate;
    private String hash;
}
