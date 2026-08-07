package com.xdp.so.stavian.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

// BA spec v0.1-9 mục 22 — Delivery sync SAP → SiciX daily (Stavian only).
// Refactor 2026-07-04: move từ com.xdp.so.model.SoDelivery (table so_delivery) sang stavian module.
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "sta_so_delivery",
        indexes = {
                @Index(name = "sta_so_delivery_idx_header", columnList = "companyId, headerId"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoDeliveryExt extends PersistableEntity<Long> {

    @Id Long id;

    // SAP trả field format "CODE - Description" — length tăng để accommodate. Xem StaSoPaymentExt.
    @Column(nullable = false, length = 40) String sapSoDoc;
    Integer sapSoItem;
    Long headerId;
    Long transactionId;

    BigDecimal orderQuantity;
    BigDecimal openQuantity;
    BigDecimal doPgiQuantity;
    BigDecimal doNotPgiQuantity;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant contractDate;
    @Column(length = 100) String contractNo;

    @Column(length = 100) String paymentStatus;
    BigDecimal downPaymentAmount;
    BigDecimal balanceAmount;
    BigDecimal depositAmount;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant depositDueDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant depositDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant balanceDueDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant balanceDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant lcDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant lcOpenDueDate;
    Integer lateOfBalance;
    Integer lateOfDeposit;
    Integer lateOfOpeningLc;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant blDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant ata;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant atd;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta01;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta02;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta03;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta04;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant eta05;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd01;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd02;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd03;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd04;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant etd05;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant sapSyncedAt;
}
