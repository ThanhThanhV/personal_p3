package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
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
@Table(
        name = "price_publish_run",
        indexes = {
                @Index(name = "idx_price_publish_run_policy", columnList = "companyId, policyId, createDate"),
                @Index(name = "idx_price_publish_run_code",   columnList = "runCode", unique = true)
        }
)
public class PricePublishRun extends PersistableEntity<Long> {

    @Id
    private Long id;

    /** "APPROVE-{policyCode}-{currentTimeMillis}" */
    private String runCode;

    private String policyCode;

    private Long policyId;

    /** APPROVE */
    private String runType;

    /** EXPIRE_AND_INSERT | SKIP_EXISTING | OVERRIDE_EXISTING | ERROR_IF_EXISTS */
    private String publishMode;

    /** Snapshot payload phẳng đã gửi event-builder */
    @Column(columnDefinition = "jsonb")
    private String requestPayload;

    /** SUCCESS | PARTIAL_ERROR | FAILED */
    private String runStatus;

    private Integer totalCount;
    private Integer successCount;
    private Integer errorCount;

    public static PricePublishRun of(Long companyId, Long policyId, String policyCode,
                                     String runCode, String publishMode, String requestPayload,
                                     String requester, Instant now) {
        return PricePublishRun.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .policyId(policyId)
                .policyCode(policyCode)
                .runCode(runCode)
                .runType(com.xdp.condition.sdk.utils.ConditionConstants.RUN_TYPE_APPROVE)
                .publishMode(publishMode)
                .requestPayload(requestPayload)
                .runStatus(ConditionConstants.RUN_STATUS_RUNNING)
                .totalCount(0)
                .successCount(0)
                .errorCount(0)
                .createDate(now)
                .modifiedDate(now)
                .createBy(requester)
                .updateBy(requester)
                .status(1)
                .build();
    }
}
