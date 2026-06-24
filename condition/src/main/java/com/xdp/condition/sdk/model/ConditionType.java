package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        @Index(name = "idx_condition_type_lookup", columnList = "companyId, status, fieldKey"),
        @Index(name = "idx_condition_type_fieldkey", columnList = "fieldKey, companyId")
})
public class ConditionType extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String fieldKey;
    @Column(columnDefinition = "text")
    private String description;
    private String application;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> configs;
    private String sourceType; //api,custom
    @Column(columnDefinition = "TEXT[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> tags;

    public static ConditionType of(RequestContext context, ConditionTypeDTO dto) {
        Instant now = context.getRequestTime();

        return ConditionType.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .fieldKey(dto.getFieldKey())
                .description(dto.getDescription())
                .application(dto.getApplication())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ConditionConstants.ENTITY_ACTIVE)
                .configs(dto.getConfigs())
                .sourceType(dto.getSourceType() != null ? dto.getSourceType() : "custom")
                .tags(dto.getTags())
                .build();
    }

    public void update(RequestContext context, ConditionTypeDTO dto) {
        this.setCode(dto.getCode());
        this.setName(dto.getName());
        this.setApplication(dto.getApplication());
        this.setFieldKey(dto.getFieldKey());
        this.setConfigs(dto.getConfigs());
        this.setTags(dto.getTags());
        this.setStatus(Optional.of(dto.getStatus()).orElse(getStatus()));
        // Audit
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
        this.setDescription(dto.getDescription());
    }

}
