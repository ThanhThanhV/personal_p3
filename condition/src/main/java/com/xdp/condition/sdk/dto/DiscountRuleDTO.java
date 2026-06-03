package com.xdp.condition.sdk.dto;

import com.xdp.condition.sdk.model.DiscountRule;
import com.xdp.condition.sdk.utils.DateUtils;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Payload chiết khấu")
public class DiscountRuleDTO extends BaseRuleDTO {

    @ArraySchema(schema = @Schema(description = "Danh sách dòng chiết khấu"))
    List<DiscountRuleLineDTO> items;

    public DiscountRule toEntity() {
        return DiscountRule.builder()
                .id(getId())
                .companyId(getCompanyId())
                .parentId(getParentId())
                .rootId(getRootId())
                .level(getLevel())
                .path(getPath())
                .code(getCode())
                .name(getName())
                .fromDate(DateUtils.normalizeFromDate(getFromDate()))
                .toDate(DateUtils.normalizeToDate(getToDate()))
                .priority(getPriority())
                .inheritMode(getInheritMode())
                .description(getDescription())
                .configs(getConfigs())
                .status(getStatus())
                .build();
    }

    public static DiscountRuleDTO of(
            DiscountRule entity,
            Map<String, Object> configs,
            List<DiscountRuleLineDTO> items
    ) {
        return DiscountRuleDTO.builder()
                .id(entity.getId())
                .companyId(entity.getCompanyId())
                .parentId(entity.getParentId())
                .rootId(entity.getRootId())
                .level(entity.getLevel())
                .path(entity.getPath())
                .code(entity.getCode())
                .name(entity.getName())
                .fromDate(entity.getFromDate())
                .toDate(entity.getToDate())
                .priority(entity.getPriority())
                .inheritMode(entity.getInheritMode())
                .description(entity.getDescription())
                .configs(configs)
                .status(entity.getStatus())
                .items(items)
                .build();
    }

}