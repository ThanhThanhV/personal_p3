package com.xdp.so.stavian.model;

import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "sta_so_transaction_ext",
        indexes = @Index(name = "sta_so_transaction_ext_unique", columnList = "soTransactionId", unique = true)
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoTransactionExt extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long soTransactionId;

    String itemCategoryCode;
    String taxClassificationCode;
    String taxCode;
    String lotNo;

    // Field business Stavian riêng cho dòng — KHÔNG trùng cột SAP pol/pod/firstDeliveryDate/...
    // trên so_transaction (khác mục đích).
    String originPointCode;
    String destinationPointCode;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
