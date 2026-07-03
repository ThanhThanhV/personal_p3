package com.xdp.condition.sdk.model;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(
        name = "item_price_history",
        indexes = {
                @Index(name = "idx_item_price_history_price", columnList = "companyId, itemPriceId"),
                @Index(name = "idx_item_price_history_run",   columnList = "companyId, runCode")
        }
)
public class ItemPriceHistory extends PersistableEntity<Long> {

    @Id
    private Long id;

    private Long itemPriceId;

    private String runCode;

    /** INSERT | UPDATE | EXPIRE_AND_INSERT */
    private String actionType;

    @Column(precision = 19, scale = 6)
    private BigDecimal oldPrice;

    @Column(precision = 19, scale = 6)
    private BigDecimal newPrice;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> details;

    public static ItemPriceHistory of(Long companyId, Long itemPriceId, String runCode,
                                      String actionType, BigDecimal oldPrice, BigDecimal newPrice,
                                      Map<String, Object> details,
                                      String requester, Instant now) {
        return ItemPriceHistory.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .itemPriceId(itemPriceId)
                .runCode(runCode)
                .actionType(actionType)
                .oldPrice(oldPrice)
                .newPrice(newPrice)
                .details(details)
                .createDate(now)
                .modifiedDate(now)
                .createBy(requester)
                .updateBy(requester)
                .status(1)
                .build();
    }
}
