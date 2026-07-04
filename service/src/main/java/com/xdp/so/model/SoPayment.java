package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * BA spec v0.1-9 mục 23 (Thông tin thanh toán). Batch daily SAP→SiciX (CCC bán nội địa).
 * Tracking per document number: Document Type / Sales Order ref / Payment dates / Overdue.
 * Key: {@code (companyId, documentNumber)}.
 */
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "so_payment",
        indexes = {
                @Index(name = "so_payment_idx_so",       columnList = "companyId, salesOrder"),
                @Index(name = "so_payment_idx_customer", columnList = "companyId, customerAccount"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoPayment extends PersistableEntity<Long> {

    @Id Long id;

    @Column(nullable = false, length = 20) String documentNumber;
    @Column(length = 10) String documentType;
    @Column(length = 20) String salesOrder;
    Integer sapSoItem;
    Long headerId;

    @Column(length = 20) String profitCenter;
    @Column(length = 20) String salesOfficeCode;
    @Column(length = 20) String salesGroupCode;
    @Column(length = 20) String customerAccount;
    @Column(length = 20) String accountNumber;
    @Column(length = 50) String searchTerm2;
    @Column(length = 50) String customerReference;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant documentDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant postingDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant baselineDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant paymentDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant netDueDateOriginal;

    @Column(length = 10) String paymentTerm;
    @Column(length = 10) String currency;
    @Column(length = 10) String localCurrency;
    @Column(length = 10) String netDueDateSymbol;
    Integer daysOverdue;
    BigDecimal baseAmountDocCurrency;
    BigDecimal baseAmountLocalCurrency;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant sapSyncedAt;
}
