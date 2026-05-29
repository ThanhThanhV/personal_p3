package com.xdp.condition.sdk.model;

import com.xdp.lib.dto.RequestContext;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Entity
@Table(
        name = "discount_rule",
        indexes = {
                @Index(
                        name = "discount_rule_idx_company_status",
                        columnList = "companyId, status"
                ),
                @Index(
                        name = "discount_rule_idx_parent",
                        columnList = "companyId, parentId"
                ),
                @Index(
                        name = "discount_rule_idx_root",
                        columnList = "companyId, rootId"
                ),
                @Index(
                        name = "discount_rule_idx_effective",
                        columnList = "companyId, status, fromDate, toDate"
                ),
                @Index(
                        name = "discount_rule_idx_priority",
                        columnList = "companyId, status, level, priority"
                ),
                @Index(
                        name = "discount_rule_idx_code",
                        columnList = "companyId, code"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRule extends BaseRule {

    public static DiscountRule ofCreate(RequestContext context, DiscountRule request) {
        DiscountRule entity = DiscountRule.builder()
                .parentId(request.getParentId())
                .rootId(request.getRootId())
                .level(request.getLevel())
                .path(request.getPath())
                .code(request.getCode())
                .name(request.getName())
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .priority(request.getPriority())
                .inheritMode(request.getInheritMode())
                .description(request.getDescription())
                .configs(request.getConfigs())
                .build();

        entity.initCreate(context);
        return entity;
    }

    public void ofUpdate(RequestContext context, DiscountRule request) {
        applyUpdate(context, request);
    }

}