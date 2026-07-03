package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicyItemEffective;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PricePolicyItemEffectiveDTO extends XDPBaseDTO {

    @Schema(description = "ID chính sách giá")
    private Long policyId;

    @Schema(description = "Cấp độ áp dụng: ITEM | ITEM_GROUP | CATEGORY | BRAND")
    private String scope;

    @Schema(description = "ID đối tượng từ service ngoài (itemId / groupId / categoryId / brandId)")
    private Long refId;

    @Schema(description = "Mã đối tượng — lưu denormalized")
    private String refCode;

    @Schema(description = "Tên đối tượng — lưu denormalized")
    private String refName;

    @Schema(description = "Loại hiệu lực: FIXED | PERIOD")
    private String effectiveType;

    @Schema(description = "Loại kỳ: MONTHLY | QUARTERLY | YEARLY | CUSTOM. Null khi effectiveType=FIXED.")
    private String periodType;

    @Schema(description = "Ngày bắt đầu kỳ tùy chỉnh. Chỉ dùng khi periodType=CUSTOM.")
    private LocalDate customFrom;

    @Schema(description = "Ngày kết thúc kỳ tùy chỉnh. Chỉ dùng khi periodType=CUSTOM.")
    private LocalDate customTo;

    @Schema(description = "Thứ tự ưu tiên trong cùng scope — số nhỏ = ưu tiên cao hơn. Mặc định 100.")
    private Integer priority;

    public static PricePolicyItemEffectiveDTO fromEntity(PricePolicyItemEffective e) {
        PricePolicyItemEffectiveDTO dto = PricePolicyItemEffectiveDTO.builder()
                .policyId(e.getPolicyId())
                .scope(e.getScope())
                .refId(e.getRefId())
                .refCode(e.getRefCode())
                .refName(e.getRefName())
                .effectiveType(e.getEffectiveType())
                .periodType(e.getPeriodType())
                .customFrom(e.getCustomFrom())
                .customTo(e.getCustomTo())
                .priority(e.getPriority())
                .build();
        dto.setAuditFields(e.getCompanyId(), e.getCreateDate(), e.getCreateBy(),
                e.getModifiedDate(), e.getUpdateBy(), e.getVersion(), e.getStatus());
        dto.setId(e.getId());
        return dto;
    }
}
