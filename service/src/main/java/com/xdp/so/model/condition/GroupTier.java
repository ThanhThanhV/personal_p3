package com.xdp.so.model.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.GroupTierDTO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class GroupTier extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String type;
    private String code;
    private String name;
    @Column(columnDefinition = "text")
    private String description;
    private Integer level;

    public GroupTierDTO toDTO() {
        return GroupTierDTO.builder()
                .id(getId())
                .type(getType())
                .code(getCode())
                .name(getName())
                .description(getDescription())
                .level(getLevel())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .modifiedDate(getModifiedDate())
                .updateBy(getUpdateBy())
                .status(getStatus())
                .version(getVersion())
                .build();
    }

    public static GroupTier of(RequestContext context,String type, GroupTierDTO dto) {
        return GroupTier.builder()
                .type(type)
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .description(dto.getDescription())
                .level(dto.getLevel())
                .createBy(context.getRequester())
                .createDate(new Date())
                .modifiedDate(new Date())
                .updateBy(context.getRequester())
                .build();
    }
}
