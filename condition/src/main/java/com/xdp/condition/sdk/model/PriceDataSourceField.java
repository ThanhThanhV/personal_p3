package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(name = "price_data_source_field")
public class PriceDataSourceField extends PersistableEntity<Long> {

    @Id
    private Long id;
    private Long priceDataSourceId;
    private String fieldKey;
    private String fieldName;
    private String type;
    private String role;
    private Boolean isBase;
    private Boolean isFormula;
    private Boolean isJoin;
    private Integer priority;

    public static PriceDataSourceField of(RequestContext context, PriceDataSourceFieldDTO dto) {
        Instant now = context.getRequestTime();
        return PriceDataSourceField.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .priceDataSourceId(dto.getPriceDataSourceId())
                .fieldKey(dto.getFieldKey())
                .fieldName(dto.getFieldName())
                .type(dto.getType())
                .role(dto.getRole())
                .isBase(dto.getIsBase())
                .isFormula(dto.getIsFormula())
                .isJoin(dto.getIsJoin())
                .createDate(now).modifiedDate(now)
                .createBy(context.getRequester()).updateBy(context.getRequester())
                .priority(dto.getPriority())
                .build();
    }

    public void update(RequestContext context, PriceDataSourceFieldDTO dto) {
        this.setFieldName(dto.getFieldName());
        this.setType(dto.getType());
        this.setRole(dto.getRole());
        this.setIsBase(dto.getIsBase());
        this.setIsFormula(dto.getIsFormula());
        this.setIsJoin(dto.getIsJoin());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}
