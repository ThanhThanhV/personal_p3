package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricingFormulaVersion;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PricingFormulaVersionDTO {

    private Long id;
    private Long formulaId;
    private String versionCode;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.FormulaVersionStatus */
    private String status;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    /** Expression lưu text thô. */
    private String expression;
    private String createBy;
    private Instant createDate;
    private String updateBy;
    private Instant modifiedDate;

    public static PricingFormulaVersionDTO fromEntity(PricingFormulaVersion entity) {
        return PricingFormulaVersionDTO.builder()
                .id(entity.getId())
                .formulaId(entity.getFormulaId())
                .versionCode(entity.getVersionCode())
                .status(entity.getStatus())
                .effectiveFrom(entity.getEffectiveFrom())
                .effectiveTo(entity.getEffectiveTo())
                .expression(entity.getExpression())
                .createBy(entity.getCreateBy())
                .createDate(entity.getCreateDate())
                .updateBy(entity.getUpdateBy())
                .modifiedDate(entity.getModifiedDate())
                .build();
    }
}
