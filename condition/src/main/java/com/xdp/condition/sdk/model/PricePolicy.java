package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * Chính sách giá — định nghĩa cách tính giá bán cho một tập sản phẩm/khách hàng.
 * Vòng đời: DRAFT → PENDING_APPROVE → APPROVED | REJECTED.
 */
@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "price_policy",
        indexes = {
                @Index(name = "idx_price_policy_cid_status",  columnList = "companyId, status"),
                @Index(name = "idx_price_policy_cid_code",    columnList = "companyId, code", unique = true)
        }
)
public class PricePolicy extends PersistableEntity<Long> {

    /**
     * Khoá chính — Snowflake ID, sinh tự động khi tạo mới.
     */
    @Id
    private Long id;

    /**
     * Mã định danh duy nhất trong cùng companyId.
     * Bất biến sau khi tạo (không thể sửa).
     * Ví dụ: {@code PHONE_HP_COST_PLUS}
     */
    private String code;

    /**
     * Tên mô tả ngắn gọn, dễ đọc của chính sách.
     * Bắt buộc, có thể sửa ở trạng thái DRAFT.
     */
    private String name;

    /**
     * Thứ tự ưu tiên khi áp dụng nhiều chính sách đồng thời.
     * Giá trị nhỏ hơn = ưu tiên cao hơn. Mặc định: 100.
     */
    private Integer priority;

    /**
     * Nhóm chính sách — dùng để phân loại hoặc lọc theo nghiệp vụ.
     * Không bắt buộc. Ví dụ: {@code PHONE}, {@code LAPTOP}.
     */
    private String policyGroup;

    /**
     * Mã nguồn dữ liệu giá (tham chiếu tới bảng price_data_source).
     * Xác định nguồn base price dùng để tính toán.
     * Bắt buộc.
     */
    private String sourceCode;

    /**
     * Đơn vị tiền tệ áp dụng.
     * Mặc định: {@code VND}. Ví dụ: {@code USD}, {@code EUR}.
     */
    private String currency;

    /**
     * Chế độ ghi item_price khi Approve & Publish.
     * Các giá trị hợp lệ:
     * <ul>
     *   <li>{@code EXPIRE_AND_INSERT}  — Hết hạn giá cũ, chèn giá mới</li>
     *   <li>{@code SKIP_EXISTING}      — Bỏ qua nếu đã tồn tại giá</li>
     *   <li>{@code OVERRIDE_EXISTING}  — Ghi đè giá hiện tại</li>
     *   <li>{@code ERROR_IF_EXISTS}    — Báo lỗi nếu đã tồn tại</li>
     * </ul>
     */
    private String publishMode;

    /**
     * Mô tả chi tiết mục đích và phạm vi áp dụng của chính sách.
     * Lưu dạng text không giới hạn độ dài.
     */
    @Column(columnDefinition = "text")
    private String description;

    /**
     * Ngày bắt đầu hiệu lực của chính sách (timezone UTC).
     * Null = áp dụng ngay từ khi tạo.
     */
    private Instant fromDate;

    /**
     * Ngày kết thúc hiệu lực (timezone UTC).
     * Null = không có ngày hết hạn.
     * Phải sau hoặc bằng {@code fromDate} nếu cả hai đều có giá trị.
     */
    private Instant toDate;

    /**
     * Trạng thái workflow của chính sách.
     * Các giá trị hợp lệ:
     * <ul>
     *   <li>{@code DRAFT}           — Nháp, có thể chỉnh sửa</li>
     *   <li>{@code PENDING_APPROVE} — Đã gửi duyệt, chờ phê duyệt</li>
     *   <li>{@code APPROVED}        — Đã duyệt, chỉ đọc</li>
     *   <li>{@code REJECTED}        — Bị từ chối, cần tạo lại</li>
     * </ul>
     * Khởi tạo mặc định: {@code DRAFT}.
     * Tách biệt hoàn toàn với {@code status} (int) — trường soft-delete từ PersistableEntity.
     */
    private String state;

    /**
     * Factory method — tạo entity mới từ DTO và context của request.
     * Tự động sinh Snowflake ID, gán state = DRAFT, status = 1 (active).
     */
    public static PricePolicy of(RequestContext context, PricePolicyDTO dto) {
        Instant now = context.getRequestTime();
        return PricePolicy.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .priority(dto.getPriority() != null ? dto.getPriority() : 100)
                .policyGroup(dto.getPolicyGroup())
                .sourceCode(dto.getSourceCode())
                .currency(dto.getCurrency())
                .publishMode(dto.getPublishMode())
                .description(dto.getDescription())
                .fromDate(dto.getFromDate())
                .toDate(dto.getToDate())
                .state("DRAFT")
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(dto.getStatus())
                .build();
    }

    /**
     * Áp dụng thay đổi từ DTO vào entity đang tồn tại.
     * Chỉ được gọi khi {@code state == DRAFT}.
     * {@code code} không bao giờ được cập nhật qua method này.
     */
    public void update(RequestContext context, PricePolicyDTO dto) {
        this.name        = dto.getName();
        this.priority    = dto.getPriority();
        this.policyGroup = dto.getPolicyGroup();
        this.sourceCode   = dto.getSourceCode();
        this.currency     = dto.getCurrency();
        this.publishMode  = dto.getPublishMode();
        this.description  = dto.getDescription();
        this.fromDate    = dto.getFromDate();
        this.toDate      = dto.getToDate();
        this.setStatus(dto.getStatus());
        this.setModifiedDate(Instant.now());
        this.setUpdateBy(context.getRequester());
    }
}
