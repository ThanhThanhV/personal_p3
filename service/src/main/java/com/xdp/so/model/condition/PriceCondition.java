package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.PriceConditionDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@SqlResultSetMappings({
        @SqlResultSetMapping(
                name = "PriceConditionDTOBase",
                classes = @ConstructorResult(
                        targetClass = PriceConditionDTO.class,
                        columns = {
                                @ColumnResult(name = "id", type = Long.class),
                                @ColumnResult(name = "code", type = String.class),
                                @ColumnResult(name = "name", type = String.class),
                                @ColumnResult(name = "fromDate", type = Date.class),
                                @ColumnResult(name = "toDate", type = Date.class),
                                @ColumnResult(name = "discountType", type = String.class),
                                @ColumnResult(name = "discountValue", type = BigDecimal.class),
                                @ColumnResult(name = "description", type = String.class),
                                @ColumnResult(name = "status", type = Integer.class),
                                @ColumnResult(name = "createDate", type = Date.class),
                                @ColumnResult(name = "createBy", type = String.class),
                                @ColumnResult(name = "modifiedDate", type = Date.class),
                                @ColumnResult(name = "updateBy", type = String.class)
                        }
                ))
})

@NamedNativeQueries(value = {
        @NamedNativeQuery(
                name = "PriceCondition.search",
                query = """
                        select pc.id             as id,
                               pc.code           as code,
                               pc.name           as name,
                               pc.from_date      as fromDate,
                               pc.to_date        as toDate,
                               pc.discount_type  as discountType,
                               pc.discount_value as discountValue,
                               pc.description    as description,
                               pc.status         as status,
                               pc.create_date    as createDate,
                               pc.create_by      as createBy,
                               pc.modified_date  as modifiedDate,
                               pc.update_by      as updateBy
                        from {h-schema}price_condition pc
                        where pc.company_id = :cid
                          and (pc.discount_type = :discountType or :discountType = '#')
                          and (:keyword = '#' or LOWER(unaccent(concat(pc.code, ' ', pc.name, ' ', coalesce(pc.description, '')))) like
                                                lower(unaccent(concat('%', cast(:keyword as text), '%'))))
                          and (pc.status = :status or :status = -1)
                        """,
                resultSetMapping = "PriceConditionDTOBase"),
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
        @Index(name = "idx_condition_active_time", columnList = "status, fromDate, toDate,companyId")
})

public class PriceCondition extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> condition;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date fromDate;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date toDate;
    private String discountType; // percent, amount, fix
    private BigDecimal discountValue;
    @Column(columnDefinition = "text")
    private String description;
    private Integer status;

    public static PriceCondition ofCreate(RequestContext context, PriceConditionDTO request) {
        return PriceCondition.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(request.getCode())
                .name(request.getName())
                .condition(request.getCondition())
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .createBy(context.getRequester())
                .createDate(new Date())
                .updateBy(context.getRequester())
                .modifiedDate(new Date())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .build();
    }

    public PriceConditionDTO toDTO() {
        return PriceConditionDTO.builder()
                .id(getId())
                .companyId(getCompanyId())
                .code(getCode())
                .name(getName())
                .condition(getCondition())
                .fromDate(getFromDate())
                .toDate(getToDate())
                .discountType(getDiscountType())
                .discountValue(getDiscountValue())
                .status(getStatus())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .build();
    }
}
