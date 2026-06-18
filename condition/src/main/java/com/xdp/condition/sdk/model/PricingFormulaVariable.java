package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * Biến dùng trong formula — thư viện biến chung, không gắn với version cụ thể.
 * variableCode phải unique trong cùng formulaCode.
 * Loại biến: MAIN_SOURCE_FIELD | DATA_SOURCE | PARAMETER | CONSTANT
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_variable",
        indexes = {
                @Index(name = "idx_pfv_formula_code", columnList = "companyId, formulaCode")
        }
)
public class PricingFormulaVariable extends PersistableEntity<Long> {

    @Id
    private Long id;

    private String formulaCode;

    /** Unique trong phạm vi cùng formulaCode — validate ở service. */
    private String variableCode;

    /** MAIN_SOURCE_FIELD | DATA_SOURCE | PARAMETER | CONSTANT */
    private String variableType;

    /** DATA_SOURCE: mã nguồn; MAIN_SOURCE_FIELD: cố định = "POLICY_SOURCE". */
    private String sourceCode;

    private String valueField;

    /** Join keys, comma-separated. Ví dụ: "itemId,siteId" */
    private String joinKeys;

    /** SUM | FIRST | LATEST | MAX | MIN — dùng khi biến trả nhiều dòng. */
    private String aggregateType;

    /** ERROR | DEFAULT_ZERO | SKIP | DEFAULT_VALUE */
    private String missingStrategy;

    /** Dùng khi missingStrategy=DEFAULT. */
    private String defaultValue;

    public static PricingFormulaVariable of(RequestContext context, String formulaCode, PricingFormulaVariableDTO dto) {
        Instant now = context.getRequestTime();
        return PricingFormulaVariable.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaCode(formulaCode)
                .variableCode(dto.getVariableCode())
                .variableType(dto.getVariableType())
                .sourceCode(dto.getSourceCode())
                .valueField(dto.getValueField())
                .joinKeys(dto.getJoinKeys())
                .aggregateType(dto.getAggregateType())
                .missingStrategy(dto.getMissingStrategy())
                .defaultValue(dto.getDefaultValue())
                .status(1)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .createDate(now)
                .modifiedDate(now)
                .build();
    }

    public void update(RequestContext context, PricingFormulaVariableDTO dto) {
        this.variableCode = dto.getVariableCode();
        this.variableType = dto.getVariableType();
        this.sourceCode = dto.getSourceCode();
        this.valueField = dto.getValueField();
        this.joinKeys = dto.getJoinKeys();
        this.aggregateType = dto.getAggregateType();
        this.missingStrategy = dto.getMissingStrategy();
        this.defaultValue = dto.getDefaultValue();
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}
