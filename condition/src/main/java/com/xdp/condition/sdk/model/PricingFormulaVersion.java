package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

/**
 * Một phiên bản cụ thể của formula, chứa expression toán học.
 * Vòng đời: DRAFT → ACTIVE → ARCHIVED (khi có version mới được activate).
 * Chỉ có duy nhất 1 version ACTIVE tại mỗi thời điểm trong cùng formula.
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_version",
        indexes = {
                @Index(name = "idx_pfver_formula", columnList = "formulaId"),
                @Index(name = "idx_pfver_formula_code", columnList = "formulaId, versionCode", unique = true)
        }
)
public class PricingFormulaVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long formulaId;

    private Long companyId;

    /** Auto-generate: v1, v2, ... — unique trong formula. */
    private String versionCode;

    /** DRAFT | ACTIVE | ARCHIVED */
    private String status;

    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    /** Biểu thức tính giá, lưu dạng text thô. Ví dụ: {cost_price}+{transport_fee}*1.1 */
    @Column(columnDefinition = "text")
    private String expression;

    private String createBy;

    private java.time.Instant createDate;

    private String updateBy;

    private java.time.Instant modifiedDate;
}
