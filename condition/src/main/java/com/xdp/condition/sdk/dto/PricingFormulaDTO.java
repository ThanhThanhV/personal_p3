package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricingFormula;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
public class PricingFormulaDTO extends XDPBaseDTO {

    private String formulaCode;
    private String formulaName;
    private String groupCode;
    /** @see com.xdp.condition.sdk.utils.ConditionConstants.FormulaStatus */
    private String formulaStatus;
    private String currentActiveVersion;
    private Integer usedCount;
    private String description;

    public static PricingFormulaDTO fromEntity(PricingFormula entity) {
        PricingFormulaDTO dto = PricingFormulaDTO.builder()
                .formulaCode(entity.getFormulaCode())
                .formulaName(entity.getFormulaName())
                .groupCode(entity.getGroupCode())
                .formulaStatus(entity.getFormulaStatus())
                .currentActiveVersion(entity.getCurrentActiveVersion())
                .usedCount(entity.getUsedCount())
                .description(entity.getDescription())
                .build();
        dto.setAuditFields(
                entity.getCompanyId(),
                entity.getCreateDate(),
                entity.getCreateBy(),
                entity.getModifiedDate(),
                entity.getUpdateBy(),
                entity.getVersion(),
                entity.getStatus()
        );
        dto.setId(entity.getId());
        return dto;
    }
}
