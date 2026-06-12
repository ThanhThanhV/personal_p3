package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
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
@Table(name = "price_data_source")
public class PriceDataSource extends PersistableEntity<Long> {

    @Id
    private Long id;
    private String sourceCode;
    private String sourceName;
    @Column(columnDefinition = "text")
    private String config;
    private Integer status;
    @Column(columnDefinition = "text")
    private String note;

    public static PriceDataSource of(RequestContext context, PriceDataSourceDTO dto) {
        Instant now = context.getRequestTime();
        return PriceDataSource.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .sourceCode(dto.getSourceCode())
                .sourceName(dto.getSourceName())
                .config(dto.getConfig())
                .status(ConditionConstants.ENTITY_ACTIVE)
                .note(dto.getNote())
                .createDate(now).modifiedDate(now)
                .createBy(context.getRequester()).updateBy(context.getRequester())
                .build();
    }

    public void update(RequestContext context, PriceDataSourceDTO dto) {
        this.setSourceName(dto.getSourceName());
        this.setConfig(dto.getConfig());
        this.setNote(dto.getNote());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}