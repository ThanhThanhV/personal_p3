package com.xdp.condition.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(
        name = "price_policy_item_effective",
        indexes = {
                @Index(name = "idx_ppie_policy", columnList = "company_id, policy_id, status"),
                @Index(name = "idx_ppie_scope",  columnList = "company_id, policy_id, scope, ref_id")
        }
)
public class PricePolicyItemEffective extends PersistableEntity<Long> {

    @Id
    @Schema(description = "Snowflake ID")
    private Long id;

    @Column(name = "policy_id")
    @Schema(description = "ID chính sách giá (FK → price_policy.id)")
    private Long policyId;

    @Schema(description = "Cấp độ áp dụng: ITEM | ITEM_GROUP | CATEGORY | BRAND")
    private String scope;

    @Column(name = "ref_id")
    @Schema(description = "ID đối tượng từ service ngoài (itemId / groupId / categoryId / brandId)")
    private Long refId;

    @Column(name = "ref_code")
    @Schema(description = "Mã đối tượng — lưu denormalized để hiển thị không cần gọi lại")
    private String refCode;

    @Column(name = "ref_name")
    @Schema(description = "Tên đối tượng — lưu denormalized")
    private String refName;

    @Column(name = "effective_type")
    @Schema(description = "Loại hiệu lực: FIXED | PERIOD")
    private String effectiveType;

    @Column(name = "period_type")
    @Schema(description = "Loại kỳ: MONTHLY | QUARTERLY | YEARLY | CUSTOM. Null khi effectiveType=FIXED.")
    private String periodType;

    @Column(name = "custom_from")
    @Schema(description = "Ngày bắt đầu kỳ tùy chỉnh. Chỉ dùng khi periodType=CUSTOM.")
    private LocalDate customFrom;

    @Column(name = "custom_to")
    @Schema(description = "Ngày kết thúc kỳ tùy chỉnh. Chỉ dùng khi periodType=CUSTOM.")
    private LocalDate customTo;

    @Schema(description = "Thứ tự ưu tiên trong cùng scope — số nhỏ = ưu tiên cao hơn. Mặc định 100.")
    private Integer priority;
}
