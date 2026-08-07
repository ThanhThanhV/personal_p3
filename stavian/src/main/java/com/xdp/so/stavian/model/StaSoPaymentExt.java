package com.xdp.so.stavian.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

// BA spec v0.1-9 mục 23 — Payment sync SAP → SiciX daily (Stavian only).
// Refactor 2026-07-04: move từ com.xdp.so.model.SoPayment (table so_payment) sang stavian module.
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "sta_so_payment",
        indexes = {
                @Index(name = "sta_so_payment_idx_so",       columnList = "companyId, salesOrder"),
                @Index(name = "sta_so_payment_idx_customer", columnList = "companyId, customerAccount"),
        }
)
@IdClass(Identity.class)
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoPaymentExt extends PersistableEntity<Long> {

    @Id Long id;

    // SAP trả các field format "CODE - Full Description" (VD "1001 - Công ty cổ phần Stavian Hóa Chất"
    // hoặc "T014 - 100% After 10 days from baseline date"). Length tăng lên 255 để accommodate.
    // Data ASCII code-only sẽ ngắn (dưới 20 chars) nhưng field description Việt Nam có thể ~50-80 chars.
    @Column(nullable = false, length = 40) String documentNumber;
    @Column(length = 100) String documentType;
    @Column(length = 40) String salesOrder;
    Integer sapSoItem;
    Long headerId;

    @Column(length = 255) String profitCenter;
    @Column(length = 100) String salesOfficeCode;
    @Column(length = 100) String salesGroupCode;
    @Column(length = 255) String customerAccount;
    @Column(length = 100) String accountNumber;
    @Column(length = 100) String searchTerm2;
    @Column(length = 100) String customerReference;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant documentDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant postingDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant baselineDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant paymentDate;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant netDueDateOriginal;

    @Column(length = 255) String paymentTerm;
    @Column(length = 20) String currency;
    @Column(length = 20) String localCurrency;
    @Column(length = 50) String netDueDateSymbol;
    Integer daysOverdue;
    BigDecimal baseAmountDocCurrency;
    BigDecimal baseAmountLocalCurrency;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE") Instant sapSyncedAt;
}
