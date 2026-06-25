package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Biến dùng trong formula — thư viện biến chung, không gắn với version cụ thể.
 * variableCode phải unique trong cùng formulaCode.
 * Loại biến: DATA_SOURCE | CONSTANT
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

    private static final java.util.regex.Pattern VARIABLE_CODE_PATTERN =
            java.util.regex.Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    @Id
    private Long id;

    private String formulaCode;

    /** Unique trong phạm vi cùng formulaCode — validate ở service. */
    private String variableCode;

    /** Tên hiển thị của biến. */
    private String variableName;

    /** DATA_SOURCE | CONSTANT */
    private String variableType;

    /** DATA_SOURCE: mã nguồn dữ liệu. */
    private String sourceCode;

    private String valueField;

    /** SUM | FIRST | LATEST | MAX | MIN — dùng khi biến DATA_SOURCE trả nhiều dòng. */
    private String aggregateType;

    /** Giá trị literal — dùng khi variableType=CONSTANT. */
    private BigDecimal constantValue;

    private String description;

    public static void validateVariableCode(String variableCode) {
        if (variableCode == null || !VARIABLE_CODE_PATTERN.matcher(variableCode).matches()) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_code_invalid);
        }
    }

    public static PricingFormulaVariable of(RequestContext context, String formulaCode, PricingFormulaVariableDTO dto) {
        validateVariableCode(dto.getVariableCode());
        Instant now = context.getRequestTime();
        return PricingFormulaVariable.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaCode(formulaCode)
                .variableCode(dto.getVariableCode())
                .variableName(dto.getVariableName())
                .variableType(dto.getVariableType())
                .sourceCode(dto.getSourceCode())
                .valueField(dto.getValueField())
                .aggregateType(dto.getAggregateType())
                .constantValue(dto.getConstantValue())
                .description(dto.getDescription())
                .status(1)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .createDate(now)
                .modifiedDate(now)
                .build();
    }

    public void update(RequestContext context, PricingFormulaVariableDTO dto) {
        validateVariableCode(dto.getVariableCode());
        this.variableCode = dto.getVariableCode();
        this.variableName = dto.getVariableName();
        this.variableType = dto.getVariableType();
        this.sourceCode = dto.getSourceCode();
        this.valueField = dto.getValueField();
        this.aggregateType = dto.getAggregateType();
        this.constantValue = dto.getConstantValue();
        this.description = dto.getDescription();
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}
