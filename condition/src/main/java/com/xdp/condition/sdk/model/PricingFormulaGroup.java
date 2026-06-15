package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PricingFormulaGroupDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "pricing_formula_group",
        indexes = {
                @Index(name = "idx_pfg_cid_code", columnList = "companyId, groupCode", unique = true)
        }
)
public class PricingFormulaGroup extends PersistableEntity<Long> {

    @Id
    private Long id;

    private String groupCode;

    private String groupName;

    public static PricingFormulaGroup of(RequestContext context, PricingFormulaGroupDTO dto) {
        Instant now = context.getRequestTime();
        return PricingFormulaGroup.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .groupCode(dto.getGroupCode())
                .groupName(dto.getGroupName())
                .status(dto.getStatus() != null ? dto.getStatus() : Constants.ENTITY_ACTIVE)
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .build();
    }

    public void update(RequestContext context, PricingFormulaGroupDTO dto) {
        this.groupName = dto.getGroupName();
        this.setStatus(dto.getStatus());
        this.setModifiedDate(Instant.now());
        this.setUpdateBy(context.getRequester());
    }
}
