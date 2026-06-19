package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicyRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Nguyên tắc tính giá (Tab 3). Dùng cho cả request (upsert) và response.")
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PricePolicyRuleDTO extends XDPBaseDTO {

    @Schema(description = "Phương pháp tính giá: SOURCE_PLUS_PERCENT | SOURCE_PLUS_AMOUNT | FIX_PRICE | FORMULA", requiredMode = Schema.RequiredMode.REQUIRED)
    private String method;

    @Schema(description = "Field nền từ nguồn dữ liệu. Bắt buộc với SOURCE_* và FORMULA.")
    private String baseField;

    @Schema(description = "% markup — chỉ dùng với SOURCE_PLUS_PERCENT. VD: 10.5 = +10.5%")
    private BigDecimal markupPercent;

    @Schema(description = "Số tiền markup cố định — chỉ dùng với SOURCE_PLUS_AMOUNT.")
    private BigDecimal markupAmount;

    @Schema(description = "Giá cố định — bắt buộc với FIX_PRICE.")
    private BigDecimal fixedPrice;

    @Schema(description = "Mã công thức — chỉ dùng với FORMULA.")
    private String formulaCode;

    @Schema(description = "Phiên bản công thức — chỉ dùng với FORMULA.")
    private String formulaVersion;

    @Schema(description = "Nhóm công thức — chỉ dùng với FORMULA.")
    private String formulaGroup;

    @Schema(description = "Kiểu làm tròn: NONE | NEAREST | UP | DOWN | CEILING | FLOOR.")
    private String roundingType;

    @Schema(description = "Bước làm tròn. Chỉ dùng khi roundingType != NONE. VD: 500 = làm tròn đến 500đ")
    private BigDecimal roundingStep;

    @Schema(description = "Giá tối thiểu sau tính toán.")
    private BigDecimal minPrice;

    @Schema(description = "Giá tối đa sau tính toán.")
    private BigDecimal maxPrice;

    @Schema(description = "Cấu hình mở rộng dạng JSON string.")
    private String configJson;

    @Schema(description = "Mã nguồn dữ liệu event-builder. Bắt buộc với mọi method.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String sourceCode;

    @Schema(description = "Danh sách fieldKey join. Bắt buộc khi method=FORMULA (>= 1 phần tử).")
    private List<String> joinField;

    @Schema(description = "Mã nhóm công thức (ref pricing_formula_group.group_code). Optional.")
    private String formulaGroupCode;

    @Schema(description = "Danh sách base fields của nguồn dữ liệu — transient, không lưu DB. Dùng để FE render dropdown baseField.", accessMode = Schema.AccessMode.READ_ONLY)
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
                .formulaGroup(e.getFormulaGroup())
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
