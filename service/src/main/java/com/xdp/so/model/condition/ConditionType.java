package com.xdp.so.model.condition;

import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import java.util.Map;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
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

    public static ConditionType of(RequestContext context, ConditionTypeDTO dto) {
        return ConditionType.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .fieldKey(dto.getFieldKey())
                .description(dto.getDescription())
                .application(dto.getApplication())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .configs(dto.getConfigs())
                .sourceType(dto.getSourceType() != null ? dto.getSourceType() : "custom")
                .build();
    }
}
