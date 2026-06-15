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
    private String formulaCode;
    private String versionCode;
    /**
     * Trạng thái vòng đời: DRAFT | ACTIVE | ARCHIVED.
     * @see com.xdp.condition.sdk.utils.ConditionConstants.FormulaVersionStatus
     */
    private String publishStatus;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private String expression;
    private String createBy;
    private Instant createDate;
    private String updateBy;
    private Instant modifiedDate;

    public static PricingFormulaVersionDTO fromEntity(PricingFormulaVersion entity) {
        return PricingFormulaVersionDTO.builder()
                .id(entity.getId())
                .formulaCode(entity.getFormulaCode())
                .versionCode(entity.getVersionCode())
                .publishStatus(entity.getPublishStatus())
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
