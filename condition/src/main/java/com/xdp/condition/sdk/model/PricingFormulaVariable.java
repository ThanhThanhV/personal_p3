package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * Biến dùng trong formula. Mỗi biến thuộc về một formula và có variableCode unique trong formula đó.
 * Các loại: MAIN_SOURCE_FIELD | DATA_SOURCE | PARAMETER | CONSTANT
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_variable",
        indexes = {
                @Index(name = "idx_pfv_formula", columnList = "formulaId")
        }
)
public class PricingFormulaVariable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long formulaId;

    private Long companyId;

    /** Unique trong phạm vi cùng formulaId — validate ở service. */
    private String variableCode;

    /** MAIN_SOURCE_FIELD | DATA_SOURCE | PARAMETER | CONSTANT */
    private String variableType;

    /** Nếu type=DATA_SOURCE: mã nguồn dữ liệu; type=MAIN_SOURCE_FIELD: cố định = "POLICY_SOURCE". */
    private String sourceCode;

    /** Field cụ thể trong source. */
    private String valueField;

    /** Danh sách field join, comma-separated. */
    private String joinKeys;

    /** ERROR | DEFAULT | SKIP */
    private String missingStrategy;

    /** Dùng khi missingStrategy=DEFAULT. */
    private String defaultValue;
}
