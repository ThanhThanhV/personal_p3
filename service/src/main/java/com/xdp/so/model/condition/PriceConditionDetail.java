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
        @Index(name = "condition_detail_idx_price_id", columnList = "companyId, priceConditionId"),
        @Index(name = "condition_detail_idx_id", columnList = "companyId, conditionId"),
        @Index(name = "condition_detail_idx_code", columnList = "companyId, conditionCode"),
        @Index(name = "condition_detail_idx_type", columnList = "companyId, conditionType")
})
public class PriceConditionDetail extends BaseEntity<Long> {

    @Id
    private Long id;
    private Long companyId;
    private Long priceConditionId;
    private String conditionType; // loại điều kiện
    private String conditionCode; // # nếu áp dụng all
    private Long conditionId;

}
