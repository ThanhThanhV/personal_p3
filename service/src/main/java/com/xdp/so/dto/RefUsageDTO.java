package com.xdp.so.dto;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.XDPBaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin sử dụng tham chiếu chéo số lượng (Service)")
public class RefUsageDTO extends XDPBaseDTO {

    @Schema(description = "Loại nguồn tham chiếu (ví dụ: SO)")
    String sourceType;

    @Schema(description = "Mã chứng từ nguồn")
    String sourceCode;

    @Schema(description = "ID dòng giao dịch nguồn")
    Long sourceTransId;

    @Schema(description = "Loại đích tham chiếu (ví dụ: DO)")
    String targetType;

    @Schema(description = "Mã chứng từ đích")
    String targetCode;

    @Schema(description = "ID dòng giao dịch đích")
    Long targetTransId;

    @Schema(description = "Số lượng tham chiếu sử dụng")
    BigDecimal quantity;

    @Schema(description = "Số lượng còn lại")
    BigDecimal remainQuantity;

    @Schema(description = "Đơn vị tính")
    String unit;

    @Schema(description = "Số lượng quy đổi theo đơn vị cơ sở")
    BigDecimal baseQuantity;

    @Schema(description = "Đơn vị tính cơ sở")
    String baseUnit;

    public RefUsageDTO(
            Long id, String sourceType, String sourceCode, Long sourceTransId,
            String targetType, String targetCode, Long targetTransId,
            BigDecimal quantity, String unit, BigDecimal baseQuantity, String baseUnit, Integer status
    ) {
        this.id = id;
        this.sourceType = sourceType;
        this.sourceCode = sourceCode;
        this.sourceTransId = sourceTransId;
        this.targetType = targetType;
        this.targetCode = targetCode;
        this.targetTransId = targetTransId;
        this.quantity = quantity;
        this.unit = unit;
        this.baseQuantity = baseQuantity;
        this.baseUnit = baseUnit;
        this.status = status;
    }

    public RefUsageDTO(
            Long id, String sourceType, String sourceCode, Long sourceTransId,
            String targetType, String targetCode, Long targetTransId,
            BigDecimal quantity, String unit, BigDecimal baseQuantity, String baseUnit,
            Long companyId, Instant createDate, String createBy, Instant modifiedDate,
            String updateBy, Long version, Integer status
    ) {
        this.id = id;
        this.sourceType = sourceType;
        this.sourceCode = sourceCode;
        this.sourceTransId = sourceTransId;
        this.targetType = targetType;
        this.targetCode = targetCode;
        this.targetTransId = targetTransId;
        this.quantity = quantity;
        this.unit = unit;
        this.baseQuantity = baseQuantity;
        this.baseUnit = baseUnit;
        this.status = status;

        // Info Audit
        setAuditFields(companyId, createDate, createBy, modifiedDate, updateBy, version, status);
    }

    public static RefUsageDTO create(RequestContext context, RefUsageDTO refUsageDTO, BaseTransactionDTO baseDTO) {
        Instant now = context.getRequestTime();
        return RefUsageDTO.builder()
                .id(SnowflakeId.getInstance().nextId())
                .sourceType(refUsageDTO.sourceType)
                .sourceCode(refUsageDTO.sourceCode)
                .sourceTransId(refUsageDTO.sourceTransId)
                .targetType(refUsageDTO.targetType)
                .targetCode(refUsageDTO.targetCode)
                .targetTransId(refUsageDTO.targetTransId)
                .quantity(refUsageDTO.quantity)
                .unit(refUsageDTO.getUnit())
                .baseQuantity(refUsageDTO.baseQuantity)
                .baseUnit(refUsageDTO.baseUnit)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .createDate(now)
                .modifiedDate(now)
                .status(Constants.ENTITY_ACTIVE)
                .isNew(true)
                .build();
    }

    public void update(RequestContext context, RefUsageDTO refUsageDTO) {
        Instant now = context.getRequestTime();

        this.quantity = refUsageDTO.getQuantity();
        this.unit = refUsageDTO.getUnit();
        this.baseQuantity = refUsageDTO.getBaseQuantity();
        this.baseUnit = refUsageDTO.getBaseUnit();

        // Audit
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(now);
    }

}
