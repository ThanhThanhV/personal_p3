package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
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
@Table(name = "price_data_source_field")
public class PriceDataSourceField extends PersistableEntity<Long> {

    @Schema(description = "ID trường dữ liệu giá")
    @Id
    private Long id;

    @Schema(description = "ID nguồn dữ liệu giá")
    private Long priceDataSourceId;

    @Schema(description = "Khóa trường")
    private String fieldKey;

    @Schema(description = "Tên trường")
    private String fieldName;

    @Schema(description = "Kiểu dữ liệu (STRING, NUMBER, DATE, BOOLEAN)")
    private String type;

    @Schema(description = "Vai trò của trường trong nguồn dữ liệu")
    private String role;

    @Schema(description = "Là trường cơ sở")
    private Boolean isBase;

    @Schema(description = "Là trường công thức")
    private Boolean isFormula;

    @Schema(description = "Là trường join (liên kết)")
    private Boolean isJoin;

    @Schema(description = "Thứ tự ưu tiên")
    private Integer priority;

    @Schema(description = "Trường bắt buộc nhập")
    private Boolean isRequired;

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
                .isRequired(dto.getIsRequired())
                .status(ConditionConstants.ACTIVE)
                .build();
    }

    public void update(RequestContext context, PriceDataSourceFieldDTO dto) {
        this.setFieldName(dto.getFieldName());
        this.setType(dto.getType());
        this.setRole(dto.getRole());
        this.setIsBase(dto.getIsBase());
        this.setIsFormula(dto.getIsFormula());
        this.setIsJoin(dto.getIsJoin());
        this.setIsRequired(dto.getIsRequired());
        this.setStatus(ConditionConstants.ACTIVE);
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}
