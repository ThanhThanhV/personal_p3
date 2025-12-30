package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.ConditionTypeDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Date;
import java.util.List;
import java.util.Map;

//@SqlResultSetMappings({
//        @SqlResultSetMapping(
//                name = "ConditionTypeDTO",
//                classes = @ConstructorResult(
//                        targetClass = ConditionTypeDTO.class,
//                        columns = {
//                                @ColumnResult(name = "id", type = Long.class),
//                                @ColumnResult(name = "code", type = String.class),
//                                @ColumnResult(name = "name", type = String.class),
//                                @ColumnResult(name = "fieldKey", type = String.class),
//                                @ColumnResult(name = "description", type = String.class),
//                                @ColumnResult(name = "status", type = Integer.class),
//                                @ColumnResult(name = "application", type = String.class)
//                        }
//                )),
//})
//
//@NamedNativeQueries(value = {
//        @NamedNativeQuery(
//                name = "ConditionType.search",
//                query = """
//                        select c.id as id, c.code as code,c.name as name,c.field_key as fieldKey,c.description as description,c.status as status,c.application as application
//                        from {h-schema}condition_type c
//                        where c.company_id = :cid
//                        and ((:search) = '#' or lower(unaccent(concat(c.code,'.',c.name,'.',coalesce(c.description,''),'.',c.field_key,'.',c.application))) like unaccent(:search))
//                        and (c.status = :status or :status = -1)
//                        """,
//                resultSetMapping = "ConditionTypeDTO"),
//})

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
