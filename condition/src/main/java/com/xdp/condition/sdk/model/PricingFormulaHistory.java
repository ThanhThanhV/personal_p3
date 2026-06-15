package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Audit log cho mọi thay đổi liên quan đến formula, variable và version.
 * Ghi trực tiếp từ service, không có service riêng.
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_history",
        indexes = {
                @Index(name = "idx_pfh_formula", columnList = "formulaId, companyId")
        }
)
public class PricingFormulaHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long formulaId;

    private Long companyId;

    /** FORMULA | VERSION | VARIABLE | FORMULA_GROUP */
    private String objectType;

    /** Mã object bị thay đổi (formulaCode, versionCode, variableCode). */
    private String objectCode;

    /** CREATE | UPDATE | ACTIVATE | ARCHIVED | CLONE | UPDATE_VARIABLES */
    private String action;

    @Column(columnDefinition = "text")
    private String detail;

    private String createBy;

    private Instant createDate;
}
