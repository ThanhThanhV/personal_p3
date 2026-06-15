package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricingFormulaGroup;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
public class PricingFormulaGroupDTO extends XDPBaseDTO {

    private String groupCode;
    private String groupName;

    public static PricingFormulaGroupDTO fromEntity(PricingFormulaGroup entity) {
        PricingFormulaGroupDTO dto = PricingFormulaGroupDTO.builder()
                .groupCode(entity.getGroupCode())
                .groupName(entity.getGroupName())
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
