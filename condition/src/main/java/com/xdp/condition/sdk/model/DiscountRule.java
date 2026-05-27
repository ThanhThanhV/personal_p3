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
                @Index(name = "discount_rule_idx_find", columnList = "companyId, status, fromDate, toDate"),
                @Index(name = "discount_rule_idx_tree", columnList = "companyId, rootId, parentId"),
                @Index(name = "discount_rule_idx_code", columnList = "companyId, parentId, code, status")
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