package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@SqlResultSetMappings({
        @SqlResultSetMapping(
                name = "ConditionDTO",
                classes = @ConstructorResult(
                        targetClass = ConditionDTO.class,
                        columns = {
                                @ColumnResult(name = "id", type = Long.class),
                                @ColumnResult(name = "code", type = String.class),
                                @ColumnResult(name = "name", type = String.class),
                                @ColumnResult(name = "conditionType", type = String.class),
                                @ColumnResult(name = "parentId", type = Long.class),
                                @ColumnResult(name = "effectiveDate", type = Instant.class),
                                @ColumnResult(name = "expiryDate", type = Instant.class),
                                @ColumnResult(name = "application", type = String.class),
                                @ColumnResult(name = "status", type = Integer.class),
                                @ColumnResult(name = "createBy", type = String.class),
                                @ColumnResult(name = "createDate", type = Instant.class),
                                @ColumnResult(name = "updateBy", type = String.class),
                                @ColumnResult(name = "modifiedDate", type = Instant.class)
                        }
                )),
})

@NamedNativeQueries(value = {
        @NamedNativeQuery(
                name = "Condition.search",
                query = """
                        select c.id as id, c.code as code, c.name as name, c.condition_type as conditionType, c.parent_id as parentId,
                               c.effective_date as effectiveDate, c.expiry_date as expiryDate, c.application as application, c.status as status,
                               c.create_by as createBy, c.create_date as createDate, c.update_by as updateBy, c.modified_date as modifiedDate
                        from {h-schema}condition c
                        where c.company_id = :cid
                        and (c.application = :application or :application = '#')
                        and (c.condition_type = :conditionType or :conditionType = '#')
                        and ((:search) = '#' or lower(unaccent(concat(c.code,'.',c.name,'.',coalesce(c.description,'')))) like unaccent(:search))
                        and (c.status = :status or :status = -1)
                        """,
                resultSetMapping = "ConditionDTO"),
})

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        @Index(name = "idx_condition_code", columnList = "companyId,code,status"),
        // Primary index cho query chính
        @Index(name = "idx_condition_lookup", columnList = "companyId, application, conditionType, effectiveDate, expiryDate"),

        // Index cho JOIN
        @Index(name = "idx_condition_join", columnList = "companyId, application, conditionType"),

        // Index cho date range query (optional - nếu data lớn)
        @Index(name = "idx_condition_dates", columnList = "effectiveDate, expiryDate")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Condition extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String conditionType;
    private Long parentId;
    @Column(columnDefinition = "ltree")
    private String path;
    private String description;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant effectiveDate;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant expiryDate;

    private String application;
    private String businessKey;
    private String businessKeyParent;

    public static Condition ofCreate(RequestContext context, ConditionDTO request) {
        Instant now = context.getRequestTime();
        return Condition.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(request.getCode())
                .name(request.getName())
                .conditionType(request.getConditionType())
                .parentId(request.getParentId())
                .description(request.getDescription())
                .effectiveDate(request.getEffectiveDate())
                .expiryDate(request.getExpiryDate())
                .application(request.getApplication())
                .createBy(context.getRequester())
                .createDate(now)
                .modifiedDate(now)
                .updateBy(context.getRequester())
                .build();
    }

    public ConditionDTO toDTO() {
        return ConditionDTO.builder()
                .id(getId())
                .code(getCode())
                .name(getName())
                .conditionType(getConditionType())
                .parentId(getParentId())
                .description(getDescription())
                .effectiveDate(getEffectiveDate())
                .expiryDate(getExpiryDate())
                .application(getApplication())
                .status(getStatus())
                .path(getPath())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .build();
    }

}
