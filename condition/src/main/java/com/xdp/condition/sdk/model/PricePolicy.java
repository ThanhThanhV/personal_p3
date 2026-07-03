package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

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

    @Id
    @Schema(description = "Snowflake ID — tự sinh khi tạo mới")
    private Long id;

    @Schema(description = "Mã định danh duy nhất trong cùng companyId. Bất biến sau khi tạo.")
    private String code;

    @Schema(description = "Tên mô tả ngắn gọn của chính sách. Bắt buộc.")
    private String name;

    @Schema(description = "Độ ưu tiên khi áp dụng nhiều chính sách đồng thời. Nhỏ hơn = ưu tiên cao hơn. Mặc định 100.")
    private Integer priority;

    @Schema(description = "Nhóm chính sách — phân loại theo nghiệp vụ. Không bắt buộc.")
    private String policyGroup;

    @Schema(description = "ID nguồn dữ liệu giá (FK → price_data_source). Bắt buộc.")
    private Long dataSourceId;

    @Schema(description = "Đơn vị tiền tệ. Mặc định: VND.")
    private String currency;

    @Schema(description = "Chế độ ghi item_price khi Approve & Publish: EXPIRE_AND_INSERT | SKIP_EXISTING | OVERRIDE_EXISTING | ERROR_IF_EXISTS")
    private String publishMode;

    @Column(columnDefinition = "text")
    @Schema(description = "Mô tả chi tiết mục đích và phạm vi áp dụng.")
    private String description;

    @Schema(description = "Ngày bắt đầu hiệu lực. Khi effectiveType=FIXED: ngày approve. Khi effectiveType=PERIOD+CUSTOM: ngày đầu kỳ tùy chỉnh.")
    private Instant fromDate;

    @Schema(description = "Ngày kết thúc hiệu lực. Khi FIXED: null. Khi PERIOD+CUSTOM: ngày cuối kỳ tùy chỉnh. Khi MONTHLY/QUARTERLY/YEARLY: null (tính động lúc publish).")
    private Instant toDate;

    @Schema(description = "Loại hiệu lực giá: FIXED = cố định không kỳ hạn | PERIOD = theo kỳ")
    private String effectiveType;

    @Schema(description = "Loại kỳ khi effectiveType=PERIOD: MONTHLY | QUARTERLY | YEARLY | CUSTOM")
    private String periodType;

    @Schema(description = "Mã kỳ của lần publish gần nhất. VD: MONTHLY_2026-06, YEARLY_2026. Cập nhật tự động khi publish.")
    private String periodCode;

    @Schema(description = "Trạng thái workflow: DRAFT | PENDING_APPROVE | APPROVED | REJECTED. Thay đổi qua các endpoint /submit, /approve, /reject.")
    private String state;

    public static PricePolicy of(RequestContext context, PricePolicyDTO dto) {
        Instant now = context.getRequestTime();
        return PricePolicy.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .code(dto.getCode())
                .name(dto.getName())
                .priority(dto.getPriority() != null ? dto.getPriority() : 100)
                .policyGroup(dto.getPolicyGroup())
                .dataSourceId(dto.getDataSourceId())
                .currency(dto.getCurrency())
                .publishMode(dto.getPublishMode())
                .description(dto.getDescription())
                .fromDate(dto.getFromDate())
                .toDate(dto.getToDate())
                .effectiveType(dto.getEffectiveType())
                .periodType(dto.getPeriodType())
                .state("DRAFT")
                .createDate(now)
                .modifiedDate(now)
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(dto.getStatus())
                .build();
    }

    public void update(RequestContext context, PricePolicyDTO dto) {
        this.name         = dto.getName();
        this.priority     = dto.getPriority();
        this.policyGroup  = dto.getPolicyGroup();
        this.dataSourceId = dto.getDataSourceId();
        this.currency     = dto.getCurrency();
        this.publishMode  = dto.getPublishMode();
        this.description  = dto.getDescription();
        this.fromDate     = dto.getFromDate();
        this.toDate       = dto.getToDate();
        this.effectiveType = dto.getEffectiveType();
        this.periodType   = dto.getPeriodType();
        this.setStatus(dto.getStatus());
        this.setModifiedDate(Instant.now());
        this.setUpdateBy(context.getRequester());
    }
}
