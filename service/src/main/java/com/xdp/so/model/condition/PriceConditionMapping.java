package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Map;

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
    private String priceConditionCode;
    private String type; // condition/itemPrice/loyaltyGroup
    private String referType; // conditionType,
    private String referCode; // conditionCode
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> config;

    public static PriceConditionMapping of(Long companyId, String priceConditionCode, String type, String referType, String referCode) {
        return of(companyId, priceConditionCode, type, referType, referCode, null);
    }

    public static PriceConditionMapping of(Long companyId, String priceConditionCode, String type, String referType, String referCode, Map<String, Object> config) {
        return PriceConditionMapping.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .priceConditionCode(priceConditionCode)
                .type(type)
                .referType(referType)
                .referCode(referCode)
                .config(config)
                .build();
    }
}
