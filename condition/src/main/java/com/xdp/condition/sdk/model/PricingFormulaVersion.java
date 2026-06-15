package com.xdp.condition.sdk.model;

import com.xdp.lib.models.PersistableEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

/**
 * Một phiên bản cụ thể của formula, chứa expression toán học.
 * Vòng đời: DRAFT → ACTIVE → ARCHIVED (khi version mới được activate).
 * Chỉ có duy nhất 1 version ACTIVE tại mỗi thời điểm trong cùng formula.
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_version",
        indexes = {
                @Index(name = "idx_pfver_formula_code", columnList = "companyId, formulaCode"),
                @Index(name = "idx_pfver_formula_version_uk", columnList = "companyId, formulaCode, versionCode", unique = true)
        }
)
public class PricingFormulaVersion extends PersistableEntity<Long> {

    @Id
    private Long id;

    private String formulaCode;

    /** Auto-generate: v1, v2, ... — unique trong cùng formulaCode. */
    private String versionCode;

    /**
     * Trạng thái vòng đời của version: DRAFT | ACTIVE | ARCHIVED.
     * Tách biệt với {@code status} từ PersistableEntity (soft-delete 0/1).
     */
    private String publishStatus;

    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    /** Biểu thức tính giá, lưu dạng text thô. Ví dụ: {cost_price}+{transport_fee}*1.1 */
    @Column(columnDefinition = "text")
    private String expression;
}
