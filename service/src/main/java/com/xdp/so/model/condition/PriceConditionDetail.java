package com.xdp.so.model.condition;

import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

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
public class PriceConditionDetail extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private String priceConditionCode;
    private Long itemPriceId;
    private String itemCode;
    private String discountType;
    private BigDecimal discountValue;
    private String currency;
    private BigDecimal priceAfterDiscount;

    public static PriceConditionDetail of(Long cid, String priceConditionCode, Long itemPriceId, String itemCode, String discountType, BigDecimal discountValue, String currency, BigDecimal priceAfterDiscount) {
        return PriceConditionDetail.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(cid)
                .priceConditionCode(priceConditionCode)
                .itemPriceId(itemPriceId)
                .itemCode(itemCode)
                .discountType(discountType)
                .discountValue(discountValue)
                .currency(currency)
                .priceAfterDiscount(priceAfterDiscount)
                .build();
    }
}
