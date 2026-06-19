package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicyRule;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO trao đổi dữ liệu cho Nguyên tắc tính giá (Tab 3).
 * Dùng cho cả request (upsert) và response (trả về FE).
 * Kế thừa {@link XDPBaseDTO} để có các trường audit và id.
 */
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PricePolicyRuleDTO extends XDPBaseDTO {

    /** Phương pháp tính giá. Bắt buộc. Xem {@link PricePolicyRule#method}. */
    private String method;

    /** Field nền từ nguồn dữ liệu. Bắt buộc với SOURCE_* và FORMULA. */
    private String baseField;

    /** % markup — chỉ dùng với SOURCE_PLUS_PERCENT. */
    private BigDecimal markupPercent;

    /** Số tiền markup — chỉ dùng với SOURCE_PLUS_AMOUNT. */
    private BigDecimal markupAmount;

    /** Giá cố định — bắt buộc với FIX_PRICE. */
    private BigDecimal fixedPrice;

    /** Mã công thức — chỉ dùng với FORMULA. */
    private String formulaCode;

    /** Phiên bản công thức — chỉ dùng với FORMULA. */
    private String formulaVersion;

    /** Kiểu làm tròn: NONE | NEAREST | UP | DOWN | CEILING | FLOOR. */
    private String roundingType;

    /** Bước làm tròn. Chỉ dùng khi roundingType != NONE. */
    private BigDecimal roundingStep;

    /** Giá tối thiểu sau tính toán. */
    private BigDecimal minPrice;

    /** Giá tối đa sau tính toán. */
    private BigDecimal maxPrice;

    /** Cấu hình mở rộng JSONB. */
    private String configJson;

    /** Mã nguồn dữ liệu event-builder. Bắt buộc với mọi method. */
    private String sourceCode;

    /** Danh sách fieldKey join. Bắt buộc khi FORMULA (>= 1 phần tử). */
    private List<String> joinField;

    /** Mã nhóm công thức (ref pricing_formula_group.group_code). Optional. */
    private String formulaGroupCode;

    /**
     * Danh sách base fields của nguồn dữ liệu — transient, không lưu DB.
     * Populated bởi service khi getRule(), dùng để FE render dropdown baseField.
     */
    private List<PriceDataSourceFieldDTO> sourceFields;

    /** Chuyển đổi entity → DTO. */
    public static PricePolicyRuleDTO fromEntity(PricePolicyRule e) {
        PricePolicyRuleDTO dto = PricePolicyRuleDTO.builder()
                .method(e.getMethod())
                .baseField(e.getBaseField())
                .markupPercent(e.getMarkupPercent())
                .markupAmount(e.getMarkupAmount())
                .fixedPrice(e.getFixedPrice())
                .formulaCode(e.getFormulaCode())
                .formulaVersion(e.getFormulaVersion())
                .roundingType(e.getRoundingType())
                .roundingStep(e.getRoundingStep())
                .minPrice(e.getMinPrice())
                .maxPrice(e.getMaxPrice())
                .configJson(e.getConfigJson())
                .sourceCode(e.getSourceCode())
                .joinField(e.getJoinField())
                .formulaGroupCode(e.getFormulaGroupCode())
                .build();
        dto.setAuditFields(e.getCompanyId(), e.getCreateDate(), e.getCreateBy(),
                e.getModifiedDate(), e.getUpdateBy(), e.getVersion(), e.getStatus());
        dto.setId(e.getId());
        return dto;
    }
}
