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

    Long brokerCustomerId;
    Long consigneeCustomerId;
    Long deliveryAddressId;
    // Placeholder: chưa có logic nghiệp vụ Incoterm cụ thể — giữ String cho đến khi chốt danh mục.
    String incotermVersionId;
    String incotermTermId;
    Long originPointId;
    Long destinationPointId;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;
}
