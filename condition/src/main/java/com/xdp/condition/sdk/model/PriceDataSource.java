package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "ID nguồn dữ liệu giá", example = "123456789")
    @Id
    private Long id;

    @Schema(description = "Mã nguồn dữ liệu", example = "PRICE_SRC_001")
    private String sourceCode;

    @Schema(description = "Tên nguồn dữ liệu", example = "Bảng giá nhà cung cấp A")
    private String sourceName;

    @Schema(description = "Cấu hình nguồn dữ liệu (JSON)", example = "{\"url\": \"https://example.com/api\", \"method\": \"GET\"}")
    @Column(columnDefinition = "text")
    private String config;

    @Schema(description = "Trạng thái (1: hoạt động, 0: ngừng hoạt động)", example = "1")
    private Integer status;

    @Schema(description = "Ghi chú", example = "Nguồn dữ liệu giá từ nhà cung cấp A")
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
                .status(dto.getStatus() != null ? dto.getStatus() : ConditionConstants.ENTITY_ACTIVE)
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