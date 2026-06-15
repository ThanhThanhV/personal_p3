package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PricingFormulaDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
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
        name = "pricing_formula",
        indexes = {
                @Index(name = "idx_pf_cid_code", columnList = "companyId, formulaCode", unique = true),
                @Index(name = "idx_pf_cid_group", columnList = "companyId, groupCode")
        }
)
public class PricingFormula extends PersistableEntity<Long> {

    @Id
    private Long id;

    /** Bất biến sau khi tạo. */
    private String formulaCode;

    private String formulaName;

    private String groupCode;

    /** DRAFT / ACTIVE / INACTIVE / ARCHIVED */
    private String formulaStatus;

    /** version_code của version đang ACTIVE, cập nhật khi activate version. */
    private String currentActiveVersion;

    @Column(columnDefinition = "text")
    private String description;

    /** Số policy/rule đang dùng formula này — computed, không lưu DB. */
    @Transient
    private Integer usedCount;

    public static PricingFormula of(RequestContext context, PricingFormulaDTO dto) {
        Instant now = context.getRequestTime();
        return PricingFormula.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaCode(dto.getFormulaCode())
                .formulaName(dto.getFormulaName())
                .groupCode(dto.getGroupCode())
                .formulaStatus(dto.getFormulaStatus() != null ? dto.getFormulaStatus() : ConditionConstants.FormulaStatus.DRAFT.name())
                .description(dto.getDescription())
                .status(1)
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .build();
    }

    /** formulaCode không bao giờ được cập nhật qua method này. */
    public void update(RequestContext context, PricingFormulaDTO dto) {
        this.formulaName = dto.getFormulaName();
        this.groupCode = dto.getGroupCode();
        this.formulaStatus = dto.getFormulaStatus();
        this.description = dto.getDescription();
        this.setStatus(dto.getStatus());
        this.setModifiedDate(Instant.now());
        this.setUpdateBy(context.getRequester());
    }
}
