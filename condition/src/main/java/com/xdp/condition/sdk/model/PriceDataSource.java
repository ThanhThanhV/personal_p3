package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(
        name = "price_data_source",
        indexes = {
                @Index(name = "idx_price_data_source_cid_modified", columnList = "companyId, modifiedDate")
        }
)
public class PriceDataSource extends PersistableEntity<Long> {

    @Schema(description = "ID nguồn dữ liệu giá")
    @Id
    private Long id;

    @Schema(description = "Mã nguồn dữ liệu")
    private String sourceCode;

    @Schema(description = "Tên nguồn dữ liệu")
    private String sourceName;

    @Schema(description = "Cấu hình nguồn dữ liệu (JSON)")
    @Column(columnDefinition = "text")
    private String config;

    @Schema(description = "Trạng thái (1: hoạt động, 0: ngừng hoạt động)")
    private Integer status;

    @Schema(description = "Ghi chú")
    @Column(columnDefinition = "text")
    private String description;

    @Transient
    @Schema(description = "Danh sách trường dữ liệu")
    private List<PriceDataSourceField> fields;

    public static PriceDataSource of(RequestContext context, PriceDataSourceDTO dto) {
        Instant now = context.getRequestTime();
        return PriceDataSource.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .sourceCode(dto.getSourceCode())
                .sourceName(dto.getSourceName())
                .config(dto.getConfig())
                .status(dto.getStatus() != null ? dto.getStatus() : ConditionConstants.ENTITY_ACTIVE)
                .description(dto.getDescription())
                .createDate(now).modifiedDate(now)
                .createBy(context.getRequester()).updateBy(context.getRequester())
                .build();
    }

    public void update(RequestContext context, PriceDataSourceDTO dto) {
        this.setSourceName(dto.getSourceName());
        this.setConfig(dto.getConfig());
        this.setDescription(dto.getDescription());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
        if (dto.getStatus() != null) {
            this.setStatus(dto.getStatus());
        }
    }
}
