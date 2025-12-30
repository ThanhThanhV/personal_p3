package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.ConditionDTO;
import com.xdp.scm_so.sdk.dto.ConditionTypeDTO;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;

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
                                @ColumnResult(name = "effectiveDate", type = Date.class),
                                @ColumnResult(name = "expiryDate", type = Date.class),
                                @ColumnResult(name = "application", type = String.class),
                                @ColumnResult(name = "status", type = Integer.class),
                                @ColumnResult(name = "createBy", type = String.class),
                                @ColumnResult(name = "createDate", type = Date.class),
                                @ColumnResult(name = "updateBy", type = String.class),
                                @ColumnResult(name = "modifiedDate", type = Date.class)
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
        @Index(name = "idx_condition_code", columnList = "companyId,code,status")
})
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
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date effectiveDate;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date expiryDate;
//    @Builder.Default
//    private String sourceType = "create";
    private String application;
    private String businessKey;
    private String businessKeyParent;

    public static Condition ofCreate(RequestContext context, ConditionDTO request){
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
//                .sourceType("create")
                .application(request.getApplication())
                .createBy(context.getRequester())
                .createDate(new Date())
                .modifiedDate(new Date())
                .updateBy(context.getRequester())
                .build();
    }

    public ConditionDTO toDTO(){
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
                .businessKey(getBusinessKey())
                .businessKeyParent(getBusinessKeyParent())
//                .sourceType(getSourceType())
                .status(getStatus())
                .path(getPath())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .build();
    }
}
