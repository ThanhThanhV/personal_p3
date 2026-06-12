package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.dto.PriceConditionTypeDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.PriceConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Optional;

/**
 * A1 - Price Condition Type (SAP-style condition type, vd PR00, ZFR1, RA01, MWST...)
 */
@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(name = "price_condition_type", indexes = {
        @Index(name = "idx_pct_lookup", columnList = "companyId, status, appType"),
        @Index(name = "idx_pct_code", columnList = "companyId, code", unique = true)
})
public class PriceConditionType extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;            // PR00, ZFR1, RA01, MWST, ZMAR, ZFLR ...
    private String name;
    private String appType;         // BASE_PRICE/DISCOUNT/SURCHARGE/FREIGHT/COST/MARKUP/TAX
    private String calcType;        // FIXED_AMOUNT/PERCENTAGE/FLAT_VALUE/FORMULA/TIERED
    private String operator;        // ADD/SUBTRACT - dấu áp dụng vào tổng
    private String side;            // SALES/PURCHASING/BOTH - phạm vi áp dụng
    private String currency;        // nullable - chỉ dùng khi calcType cần giá trị tiền tệ tuyệt đối
    private String sourceType;      // MANUAL/FROM_LIST/INTEGRATION/AUTO
    private String dmnRef;          // tham chiếu bảng quyết định (nullable)
    @Column(columnDefinition = "text")
    private String formulaExpr;     // biểu thức tính (nullable, calcType=FORMULA)
    private String accountKey;      // tài khoản hạch toán (nullable)
    private boolean isStatistical;  // true = chỉ hiển thị, không cộng vào net price
    private Long parentId;          // group condition type (nullable)
    @Column(columnDefinition = "text")
    private String description;

    // Effective dating / versioning (master data)
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant validFrom;
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant validTo;        // nullable = vô hạn
    private Integer dataVersion;
    private String lifecycleStatus; // DRAFT/ACTIVE/INACTIVE/EXPIRED

    public static PriceConditionType of(RequestContext context, PriceConditionTypeDTO dto) {
        Instant now = context.getRequestTime();
        return PriceConditionType.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .appType(dto.getAppType())
                .calcType(dto.getCalcType())
                .operator(dto.getOperator())
                .side(dto.getSide())
                .currency(dto.getCurrency())
                .sourceType(dto.getSourceType())
                .dmnRef(dto.getDmnRef())
                .formulaExpr(dto.getFormulaExpr())
                .accountKey(dto.getAccountKey())
                .isStatistical(Boolean.TRUE.equals(dto.getIsStatistical()))
                .parentId(dto.getParentId())
                .description(dto.getDescription())
                .validFrom(Optional.ofNullable(dto.getValidFrom()).orElse(now))
                .validTo(dto.getValidTo())
                .dataVersion(1)
                .lifecycleStatus(Optional.ofNullable(dto.getLifecycleStatus()).orElse(PriceConditionConstants.STATUS_DRAFT))
                .createDate(now).modifiedDate(now)
                .createBy(context.getRequester()).updateBy(context.getRequester())
                .status(ConditionConstants.ENTITY_ACTIVE)
                .build();
    }

    public void update(RequestContext context, PriceConditionTypeDTO dto) {
        this.setName(dto.getName());
        this.setAppType(dto.getAppType());
        this.setCalcType(dto.getCalcType());
        this.setOperator(dto.getOperator());
        this.setSide(dto.getSide());
        this.setCurrency(dto.getCurrency());
        this.setSourceType(dto.getSourceType());
        this.setDmnRef(dto.getDmnRef());
        this.setFormulaExpr(dto.getFormulaExpr());
        this.setAccountKey(dto.getAccountKey());
        this.setStatistical(Boolean.TRUE.equals(dto.getIsStatistical()));
        this.setParentId(dto.getParentId());
        this.setDescription(dto.getDescription());
        this.setValidFrom(Optional.ofNullable(dto.getValidFrom()).orElse(getValidFrom()));
        this.setValidTo(dto.getValidTo());
        this.setLifecycleStatus(Optional.ofNullable(dto.getLifecycleStatus()).orElse(getLifecycleStatus()));
        this.setStatus(Optional.ofNullable(dto.getStatus()).orElse(getStatus()));
        // Mọi thay đổi sinh version mới phục vụ audit
        this.setDataVersion(Optional.ofNullable(getDataVersion()).orElse(0) + 1);
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }

    /** Chuyển sang trạng thái ACTIVE (Lưu & kích hoạt) */
    public void activate(RequestContext context) {
        this.setLifecycleStatus(PriceConditionConstants.STATUS_ACTIVE);
        this.setStatus(ConditionConstants.ENTITY_ACTIVE);
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(Instant.now());
    }
}
