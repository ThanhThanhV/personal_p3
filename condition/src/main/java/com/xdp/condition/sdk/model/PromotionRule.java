package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@SqlResultSetMappings({
        @SqlResultSetMapping(
                name = "PriceConditionDTOBase",
                classes = @ConstructorResult(
                        targetClass = PromotionRuleDTO.class,
                        columns = {
                                @ColumnResult(name = "id", type = Long.class),
                                @ColumnResult(name = "code", type = String.class),
                                @ColumnResult(name = "name", type = String.class),
                                @ColumnResult(name = "type", type = String.class),
                                @ColumnResult(name = "fromDate", type = Instant.class),
                                @ColumnResult(name = "toDate", type = Instant.class),
                                @ColumnResult(name = "description", type = String.class),
                                @ColumnResult(name = "status", type = Integer.class),
                                @ColumnResult(name = "createDate", type = Instant.class),
                                @ColumnResult(name = "createBy", type = String.class),
                                @ColumnResult(name = "modifiedDate", type = Instant.class),
                                @ColumnResult(name = "updateBy", type = String.class),
                                @ColumnResult(name = "tags", type = String[].class)

                        }
                ))
})

@NamedNativeQueries(value = {
        @NamedNativeQuery(
                name = "PromotionRule.search",
                query = """
                        select pr.id             as id,
                               pr.code           as code,
                               pr.name           as name,
                               pr.type           as type,
                               pr.from_date      as fromDate,
                               pr.to_date        as toDate,
                               pr.description    as description,
                               pr.status         as status,
                               pr.create_date    as createDate,
                               pr.create_by      as createBy,
                               pr.modified_date  as modifiedDate,
                               pr.update_by      as updateBy,
                               pr.tags           as tags
                        from {h-schema}promotion_rule pr
                        where pr.company_id = :cid
                          and (:keyword = '#' or LOWER(unaccent(concat(pr.code, ' ', pr.name, ' ', coalesce(pr.description, '')))) like
                                                lower(unaccent(concat('%', cast(:keyword as text), '%'))))
                          and (pr.status = :status or :status = -1)
                        """,
                resultSetMapping = "PriceConditionDTOBase"),
})

@Deprecated
@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        // Index cho date range filter trong subquery
        @Index(name = "idx_pr_dates", columnList = "id, fromDate, toDate"),

        // Alternative: nếu query theo companyId
        @Index(name = "idx_pr_lookup", columnList = "companyId, fromDate, toDate, id")
})
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionRule extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String type;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> configs;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant fromDate;

    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant toDate;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "TEXT[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> conditionRefers;

    @Column(columnDefinition = "TEXT[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> tags;

    public static PromotionRule ofCreate(RequestContext context, PromotionRuleDTO request) {
        Instant now = context.getRequestTime();

        return PromotionRule.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(request.getCode())
                .type(request.getType())
                .name(request.getName())
                .configs(request.getConfigs())
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .status(ConditionConstants.ENTITY_ACTIVE)
                .createBy(context.getRequester())
                .createDate(now)
                .updateBy(context.getRequester())
                .modifiedDate(now)
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .tags(request.getTags())
                .build();
    }

    public PromotionRuleDTO toDTO() {
        return PromotionRuleDTO.builder()
                .id(getId())
                .companyId(getCompanyId())
                .code(getCode())
                .name(getName())
                .type(getType())
                .configs(getConfigs())
                .fromDate(getFromDate())
                .toDate(getToDate())
                .status(getStatus())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .tags(getTags())
                .build();
    }

}
