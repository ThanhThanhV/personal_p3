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
        name = "price_rule",
        indexes = {
                @Index(
                        name = "price_rule_idx_company_status",
                        columnList = "companyId, status"
                ),
                @Index(
                        name = "price_rule_idx_parent",
                        columnList = "companyId, parentId"
                ),
                @Index(
                        name = "price_rule_idx_root",
                        columnList = "companyId, rootId"
                ),
                @Index(
                        name = "price_rule_idx_effective",
                        columnList = "companyId, status, fromDate, toDate"
                ),
                @Index(
                        name = "price_rule_idx_priority",
                        columnList = "companyId, status, level, priority"
                ),
                @Index(
                        name = "price_rule_idx_code",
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
public class PriceRule extends BaseRule {

    public static PriceRule ofCreate(RequestContext context, PriceRule request) {
        PriceRule entity = PriceRule.builder()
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

    public void ofUpdate(RequestContext context, PriceRule request) {
        applyUpdate(context, request);
    }

}