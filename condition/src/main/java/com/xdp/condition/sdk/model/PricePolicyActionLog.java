package com.xdp.condition.sdk.model;

import com.xdp.lib.dto.RequestContext;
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
        name = "price_policy_action_log",
        indexes = {
                @Index(name = "idx_pp_action_log_policy",  columnList = "companyId, policyId"),
                @Index(name = "idx_pp_action_log_action",  columnList = "companyId, actionType"),
                @Index(name = "idx_pp_action_log_state",   columnList = "companyId, state")
        }
)
public class PricePolicyActionLog extends PersistableEntity<Long> {

    @Id
    private Long id;

    /** policy.code */
    @Column(length = 50)
    private String code;

    /** FK → price_policy.id */
    private Long policyId;

    /** SUBMIT | START_REQUEST | APPROVE_PUBLISH | REJECT | CANCEL_REQUEST | RE_PUBLISH */
    @Column(length = 30)
    private String actionType;

    /** Tên Java method gọi log */
    @Column(length = 100)
    private String method;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant startDate;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant endDate;

    /** Thời gian thực hiện tính bằng milliseconds */
    private Double timeSync;

    /** INIT | SUCCESS | ERROR */
    @Column(length = 15)
    private String state;

    /** JSON result khi SUCCESS; error message khi ERROR */
    @Column(columnDefinition = "TEXT")
    private String messageError;

    /** Stack trace — chỉ ghi khi ERROR */
    @Column(columnDefinition = "TEXT")
    private String stackTrace;

    public static PricePolicyActionLog of(RequestContext ctx,
                                          Long policyId, String code,
                                          String actionType, String method) {
        Instant now = Instant.now();
        return PricePolicyActionLog.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(ctx.getCompanyId())
                .policyId(policyId)
                .code(code)
                .actionType(actionType)
                .method(method)
                .startDate(now)
                .state("INIT")
                .createDate(now)
                .modifiedDate(now)
                .createBy(ctx.getRequester())
                .updateBy(ctx.getRequester())
                .status(1)
                .build();
    }
}
