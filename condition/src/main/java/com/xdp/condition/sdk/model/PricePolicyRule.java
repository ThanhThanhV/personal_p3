package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.StringListJsonConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Nguyên tắc tính giá của một Chính sách giá.
 * Quan hệ 1-1 với {@link PricePolicy}: mỗi policy có đúng một rule đang active.
 * Chỉ được tạo/sửa khi policy ở trạng thái DRAFT.
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "price_policy_rule",
        indexes = {
                @Index(name = "idx_price_policy_rule_policy", columnList = "companyId, policyId, method, status")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_price_policy_rule_policy", columnNames = {"company_id", "policy_id"})
        }
)
public class PricePolicyRule extends PersistableEntity<Long> {

    /**
     * Khoá chính — Snowflake ID, sinh tự động khi tạo mới.
     */
    @Schema(description = "Khoá chính Snowflake ID")
    @Id
    private Long id;

    /**
     * FK tới {@code price_policy.id}.
     * Bất biến sau khi tạo (không đổi khi update).
     */
    @Schema(description = "FK tới price_policy.id — bất biến sau khi tạo")
    private Long policyId;

    /**
     * Phương pháp tính giá. Bắt buộc.
     * Các giá trị hợp lệ:
     * <ul>
     *   <li>{@code SOURCE_PRICE}         — Lấy thẳng giá từ {@code baseField}, không markup</li>
     *   <li>{@code SOURCE_PLUS_PERCENT}  — Giá nguồn + {@code markupPercent} %</li>
     *   <li>{@code SOURCE_PLUS_AMOUNT}   — Giá nguồn + {@code markupAmount} (VND)</li>
     *   <li>{@code FIX_PRICE}            — Giá cố định theo {@code fixedPrice}</li>
     *   <li>{@code FORMULA}              — Tính theo công thức {@code formulaCode}/{@code formulaVersion}</li>
     * </ul>
     */
    @Schema(description = "Phương pháp tính giá: SOURCE_PRICE | SOURCE_PLUS_PERCENT | SOURCE_PLUS_AMOUNT | FIX_PRICE | FORMULA")
    private String method;

    /**
     * Mã field nền trong nguồn dữ liệu ({@code price_data_source_field.fieldKey}).
     * Bắt buộc với method SOURCE_PRICE, SOURCE_PLUS_PERCENT, SOURCE_PLUS_AMOUNT, FORMULA.
     * Bỏ qua với FIX_PRICE.
     * Ví dụ: {@code "costPrice"}, {@code "listPrice"}.
     */
    @Schema(description = "Field nền từ nguồn dữ liệu. Bắt buộc với SOURCE_* và FORMULA")
    private String baseField;

    /**
     * Tỷ lệ markup theo phần trăm.
     * Chỉ dùng với method {@code SOURCE_PLUS_PERCENT}.
     * Ví dụ: {@code 15.5} = markup 15.5%. Có thể âm (giảm giá).
     */
    @Schema(description = "% markup — chỉ dùng với SOURCE_PLUS_PERCENT. Có thể âm")
    @Column(precision = 19, scale = 6)
    private BigDecimal markupPercent;

    /**
     * Số tiền markup tuyệt đối (theo đơn vị tiền tệ của policy).
     * Chỉ dùng với method {@code SOURCE_PLUS_AMOUNT}.
     * Ví dụ: {@code 50000} = cộng thêm 50.000 VND. Có thể âm (giảm giá).
     */
    @Schema(description = "Số tiền markup tuyệt đối — chỉ dùng với SOURCE_PLUS_AMOUNT. Có thể âm")
    @Column(precision = 19, scale = 6)
    private BigDecimal markupAmount;

    /**
     * Giá bán cố định (theo đơn vị tiền tệ của policy).
     * Bắt buộc và là giá trị duy nhất được dùng với method {@code FIX_PRICE}. Phải &gt; 0.
     */
    @Schema(description = "Giá cố định — bắt buộc và duy nhất với FIX_PRICE. Phải > 0")
    @Column(precision = 19, scale = 6)
    private BigDecimal fixedPrice;

    /**
     * Mã công thức giá — tham chiếu theo code tới bảng {@code pricing_formula}.
     * Chỉ dùng với method {@code FORMULA}.
     * Kết hợp với {@code formulaVersion} để xác định phiên bản cụ thể.
     */
    @Schema(description = "Mã công thức giá (ref pricing_formula.code) — chỉ dùng với FORMULA")
    private String formulaCode;

    /**
     * Phiên bản công thức giá.
     * Chỉ dùng với method {@code FORMULA}. Ví dụ: {@code "v1.0"}, {@code "2025-Q1"}.
     */
    @Schema(description = "Phiên bản công thức — chỉ dùng với FORMULA. Ví dụ: v1.0, 2025-Q1")
    private String formulaVersion;

    /**
     * Nhóm công thức — group của công thức được chọn.
     * Chỉ dùng với method {@code FORMULA}.
     */
    @Schema(description = "Nhóm công thức — chỉ dùng với FORMULA")
    private String formulaGroup;

    /**
     * Kiểu làm tròn giá sau khi tính toán.
     * Các giá trị hợp lệ:
     * <ul>
     *   <li>{@code NONE}  — Không làm tròn (giữ nguyên kết quả)</li>
     *   <li>{@code FLOOR} — Làm tròn xuống theo {@code roundingStep}</li>
     *   <li>{@code CEIL}  — Làm tròn lên theo {@code roundingStep}</li>
     *   <li>{@code ROUND} — Làm tròn thường (4/5) theo {@code roundingStep}</li>
     * </ul>
     * Mặc định: {@code NONE}.
     */
    @Schema(description = "Kiểu làm tròn: NONE | FLOOR | CEIL | ROUND. Mặc định NONE")
    private String roundingType;

    /**
     * Bước làm tròn — đơn vị giá trị để làm tròn.
     * Chỉ có ý nghĩa khi {@code roundingType != NONE}.
     * Ví dụ: {@code 500} → làm tròn đến bội số của 500. Phải &gt; 0 nếu được cung cấp.
     */
    @Schema(description = "Bước làm tròn (bội số). Chỉ dùng khi roundingType != NONE. Phải > 0")
    @Column(precision = 19, scale = 6)
    private BigDecimal roundingStep;

    /**
     * Giá tối thiểu sau tất cả bước tính toán và làm tròn.
     * Null = không giới hạn dưới. Phải ≤ {@code maxPrice} nếu cả hai đều có giá trị.
     */
    @Schema(description = "Giá tối thiểu sau tính toán. Null = không giới hạn dưới. Phải <= maxPrice")
    @Column(precision = 19, scale = 6)
    private BigDecimal minPrice;

    /**
     * Giá tối đa sau tất cả bước tính toán và làm tròn.
     * Null = không giới hạn trên. Phải ≥ {@code minPrice} nếu cả hai đều có giá trị.
     */
    @Schema(description = "Giá tối đa sau tính toán. Null = không giới hạn trên. Phải >= minPrice")
    @Column(precision = 19, scale = 6)
    private BigDecimal maxPrice;

    /**
     * Cấu hình mở rộng dạng JSON — dùng cho các thuộc tính bổ sung không có cột riêng.
     * Lưu dạng {@code jsonb} trên PostgreSQL để hỗ trợ query theo trường con.
     */
    @Schema(description = "Cấu hình mở rộng dạng JSONB — cho các thuộc tính không có cột riêng")
    @Column(columnDefinition = "jsonb")
    private String configJson;

    /** Mã nguồn dữ liệu event-builder dùng cho rule. Bắt buộc với mọi method. */
    @Schema(description = "Mã nguồn dữ liệu event-builder (ref price_data_source.source_code). Bắt buộc.")
    private String sourceCode;

    /** Danh sách fieldKey để join khi tính công thức. Bắt buộc (>= 1) khi method == FORMULA. */
    @Schema(description = "Danh sách fieldKey join — bắt buộc khi FORMULA, lưu JSONB")
    @Column(columnDefinition = "jsonb")
    @Convert(converter = StringListJsonConverter.class)
    private List<String> joinField;

    /** Mã nhóm công thức. Optional. */
    @Schema(description = "Mã nhóm công thức (ref pricing_formula_group.group_code). Optional.")
    private String formulaGroupCode;

    /**
     * Factory method — tạo entity mới từ DTO và context của request.
     * Tự động sinh Snowflake ID, status = 1 (active).
     */
    public static PricePolicyRule of(RequestContext context, Long policyId, PricePolicyRuleDTO dto) {
        Instant now = context.getRequestTime();
        return PricePolicyRule.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .policyId(policyId)
                .method(dto.getMethod())
                .baseField(dto.getBaseField())
                .markupPercent(dto.getMarkupPercent())
                .markupAmount(dto.getMarkupAmount())
                .fixedPrice(dto.getFixedPrice())
                .formulaCode(dto.getFormulaCode())
                .formulaVersion(dto.getFormulaVersion())
                .formulaGroup(dto.getFormulaGroup())
                .roundingType(dto.getRoundingType())
                .roundingStep(dto.getRoundingStep())
                .minPrice(dto.getMinPrice())
                .maxPrice(dto.getMaxPrice())
                .configJson(dto.getConfigJson())
                .sourceCode(dto.getSourceCode())
                .joinField(dto.getJoinField())
                .formulaGroupCode(dto.getFormulaGroupCode())
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ConditionConstants.ACTIVE)
                .build();
    }

    /**
     * Áp dụng thay đổi từ DTO vào entity đang tồn tại.
     * {@code policyId} không bao giờ được cập nhật qua method này.
     */
    public void update(RequestContext context, PricePolicyRuleDTO dto) {
        this.method        = dto.getMethod();
        this.baseField     = dto.getBaseField();
        this.markupPercent = dto.getMarkupPercent();
        this.markupAmount  = dto.getMarkupAmount();
        this.fixedPrice    = dto.getFixedPrice();
        this.formulaCode   = dto.getFormulaCode();
        this.formulaVersion = dto.getFormulaVersion();
        this.formulaGroup  = dto.getFormulaGroup();
        this.roundingType  = dto.getRoundingType();
        this.roundingStep  = dto.getRoundingStep();
        this.minPrice      = dto.getMinPrice();
        this.maxPrice      = dto.getMaxPrice();
        this.configJson        = dto.getConfigJson();
        this.sourceCode        = dto.getSourceCode();
        this.joinField         = dto.getJoinField();
        this.formulaGroupCode  = dto.getFormulaGroupCode();
        this.setModifiedDate(Instant.now());
        this.setUpdateBy(context.getRequester());
    }
}
