package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.utils.ConditionConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PricePolicyDTO extends XDPBaseDTO {

    @Schema(description = "Mã định danh, bất biến sau khi tạo")
    private String code;

    @Schema(description = "Tên mô tả của chính sách. Bắt buộc.")
    private String name;

    @Schema(description = "Độ ưu tiên khi áp dụng đồng thời nhiều chính sách. Mặc định: 100.")
    private Integer priority;

    @Schema(description = "Nhóm phân loại chính sách. Không bắt buộc.")
    private String policyGroup;

    @Schema(description = "ID nguồn dữ liệu giá (FK → price_data_source). Bắt buộc.")
    private Long dataSourceId;

    @Schema(description = "Đơn vị tiền tệ. Mặc định: VND.")
    private String currency;

    @Schema(description = "Chế độ ghi item_price khi Approve & Publish: EXPIRE_AND_INSERT | SKIP_EXISTING | OVERRIDE_EXISTING | ERROR_IF_EXISTS")
    private String publishMode;

    @Schema(description = "Mô tả chi tiết.")
    private String description;

    @Schema(description = "Ngày bắt đầu hiệu lực (UTC). FIXED: ngày approve. PERIOD+CUSTOM: ngày đầu kỳ tùy chỉnh. MONTHLY/QUARTERLY/YEARLY: null.")
    private Instant fromDate;

    @Schema(description = "Ngày kết thúc hiệu lực (UTC). FIXED: null. PERIOD+CUSTOM: ngày cuối kỳ. MONTHLY/QUARTERLY/YEARLY: null.")
    private Instant toDate;

    @Schema(description = "Loại hiệu lực giá: FIXED = cố định | PERIOD = theo kỳ")
    private String effectiveType;

    @Schema(description = "Loại kỳ khi effectiveType=PERIOD: MONTHLY | QUARTERLY | YEARLY | CUSTOM")
    private String periodType;

    @Schema(description = "Mã kỳ của lần publish gần nhất. VD: MONTHLY_2026-06. Chỉ đọc — cập nhật tự động khi publish.")
    private String periodCode;

    @Schema(description = "Trạng thái workflow: DRAFT | PENDING_APPROVE | APPROVED | REJECTED. Chỉ đọc từ FE.")
    private String state;

    @Builder.Default
    @Schema(description = "Cấu hình workflow cho FE WorkflowTab. Populate bởi service, không lưu DB.")
    private Map<String, Object> workflowConfig = new HashMap<>();

    public static PricePolicyDTO fromEntity(PricePolicy e) {
        PricePolicyDTO dto = PricePolicyDTO.builder()
                .code(e.getCode())
                .name(e.getName())
                .priority(e.getPriority())
                .policyGroup(e.getPolicyGroup())
                .dataSourceId(e.getDataSourceId())
                .currency(e.getCurrency())
                .publishMode(e.getPublishMode())
                .description(e.getDescription())
                .fromDate(e.getFromDate())
                .toDate(e.getToDate())
                .effectiveType(e.getEffectiveType())
                .periodType(e.getPeriodType())
                .periodCode(e.getPeriodCode())
                .state(e.getState())
                .build();
        dto.setAuditFields(e.getCompanyId(), e.getCreateDate(), e.getCreateBy(),
                e.getModifiedDate(), e.getUpdateBy(), e.getVersion(), e.getStatus());
        dto.setId(e.getId());
        return dto;
    }

    public void buildConfigWorkflow() {
        if (workflowConfig == null) workflowConfig = new HashMap<>();
        workflowConfig.put("refApp",    ConditionConstants.Application.SCM_SO_SERVICE.getValue());
        workflowConfig.put("refEntity", ConditionConstants.Entity.price_policy.getValue());
        workflowConfig.put("refType",   ConditionConstants.WorkflowRootType.PRICE_POLICY.name());
        workflowConfig.put("refId",     getId());
    }
}
