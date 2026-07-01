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
        name = "sta_so_header_ext",
        indexes = @Index(name = "sta_so_header_ext_unique", columnList = "soHeaderId", unique = true)
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoHeaderExt extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long soHeaderId;

    String brokerCustomerCode;
    String consigneeCustomerCode;
    String deliveryAddressCode;
    String incotermVersionCode;
    String incotermTermCode;
    String originPointCode;
    String destinationPointCode;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
