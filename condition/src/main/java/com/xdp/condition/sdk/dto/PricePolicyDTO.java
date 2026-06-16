package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.PricePolicy;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * DTO trao đổi dữ liệu cho Chính sách giá.
 * Dùng cho cả request (tạo/cập nhật) và response (trả về FE).
 * Kế thừa {@link XDPBaseDTO} để có các trường audit và id.
 */
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PricePolicyDTO extends XDPBaseDTO {

    /** Mã định danh, bất biến sau khi tạo. Xem {@link PricePolicy#code}. */
    private String code;

    /** Tên mô tả của chính sách. Bắt buộc. */
    private String name;

    /** Độ ưu tiên khi áp dụng đồng thời nhiều chính sách. Mặc định: 100. */
    private Integer priority;

    /** Nhóm phân loại chính sách. Không bắt buộc. */
    private String policyGroup;

    /** ID nguồn dữ liệu giá (FK tới price_data_source). Bắt buộc. */
    private Long dataSourceId;

    /** Đơn vị tiền tệ. Mặc định: VND. */
    private String currency;

    /**
     * Chế độ ghi item_price khi Approve & Publish.
     * Giá trị: EXPIRE_AND_INSERT | SKIP_EXISTING | OVERRIDE_EXISTING | ERROR_IF_EXISTS.
     */
    private String publishMode;

    /** Mô tả chi tiết. */
    private String description;

    /** Ngày bắt đầu hiệu lực (UTC). Null = không giới hạn đầu. */
    private Instant fromDate;

    /** Ngày kết thúc hiệu lực (UTC). Null = không giới hạn cuối. */
    private Instant toDate;

    /**
     * Trạng thái workflow: DRAFT / PENDING_APPROVE / APPROVED / REJECTED.
     * Chỉ đọc từ phía FE — không được gửi lên để thay đổi trực tiếp.
     * Thay đổi qua các endpoint /submit, /approve, /reject.
     */
    private String state;

    /**
     * Cấu hình workflow cho FE WorkflowTab.
     * Được populate bởi service sau khi save/load (không lưu DB).
     * Chứa: refApp, refEntity, refType, refId.
     */
    @Builder.Default
    private Map<String, Object> workflowConfig = new HashMap<>();

    /** Chuyển đổi entity → DTO, map toàn bộ các trường bao gồm audit fields. */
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
                .state(e.getState())
                .build();
        dto.setAuditFields(e.getCompanyId(), e.getCreateDate(), e.getCreateBy(),
                e.getModifiedDate(), e.getUpdateBy(), e.getVersion(), e.getStatus());
        dto.setId(e.getId());
        return dto;
    }

    /**
     * Điền workflowConfig với các thông tin tham chiếu workflow.
     * Gọi sau mỗi lần save hoặc load để FE có đủ context cho WorkflowTab.
     */
    public void buildConfigWorkflow() {
        if (workflowConfig == null) workflowConfig = new HashMap<>();
        workflowConfig.put("refApp",    "scm-so-service");
        workflowConfig.put("refEntity", "price_policy");
        workflowConfig.put("refType",   "PRICE_POLICY");
        workflowConfig.put("refId",     getId());
    }
}
