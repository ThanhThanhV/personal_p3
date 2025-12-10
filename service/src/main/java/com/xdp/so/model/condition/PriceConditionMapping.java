package com.xdp.so.model.condition;

import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        @Index(name = "idx_condition_detail", columnList = "priceConditionId, conditionType, conditionCode,companyId")
})
public class PriceConditionMapping extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private Long priceConditionId;
    private String conditionType; // loại điều kiện
    private String conditionCode; // # nếu áp dụng all
    private Long conditionId;
}
