package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Table(indexes = {
        @Index(name = "idx_item_price_date", columnList = "type, fromDate, toDate, companyId"),
        @Index(name = "idx_item_price_search", columnList = "itemCode,type,currency, fromDate, toDate, companyId")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ItemPrice extends PersistableEntity<Long> {

    @Id
    Long id;

    String itemCode;

    Long itemId;

    String currency;

    BigDecimal price;

    String type; // FIX, PERIOD

    Long sourcePolicyId;

    String sourcePolicyCode;

    String publishRunCode;


    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant fromDate;


    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant toDate;

    @Column(name = "period_code")
    String periodCode;

}
