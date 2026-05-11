package com.xdp.so.model;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        @Index(name = "idx_prp_search", columnList = "promotionRuleId, itemGroup, itemPriceId, companyId")
})
public class PromotionRulePricing extends PersistableEntity<Long> {
    @Id
    private Long id;
    private Long promotionRuleId;
    private String type; // all,groupItem,item
    @Column(columnDefinition = "text")
    private String description;
    private String discountType; // percent|amount|fix
    private BigDecimal discountValue;
    private String itemGroup;
    private Long itemPriceId;
    private Integer priority;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> configs;

    private static Map<String, Integer> typePriority = Map.of("item", 1, "group", 2, "all", 3);

    public static PromotionRulePricing of(RequestContext context, PromotionRulePricingDTO request) {
        Instant now = context.getRequestTime().toInstant();
        return PromotionRulePricing.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .promotionRuleId(request.getPromotionRuleId())
                .type(request.getType())
                .description(request.getDescription())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .itemGroup(request.getItemGroup())
                .itemPriceId(request.getItemPriceId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .createDate(now)
                .modifiedDate(now)
                .priority(typePriority.get(request.getType()))
                .build();
    }

    public void setType(String type) {
        this.type = type;
        this.priority = typePriority.get(type);
    }

    public PromotionRulePricingDTO toDTO() {
        return PromotionRulePricingDTO.builder()
                .id(getId())
                .promotionRuleId(getPromotionRuleId())
                .type(getType())
                .description(getDescription())
                .discountType(getDiscountType())
                .discountValue(getDiscountValue())
                .itemGroup(getItemGroup())
                .itemPriceId(getItemPriceId())
                .companyId(getCompanyId())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .configs(getConfigs())
                .build();
    }
}
