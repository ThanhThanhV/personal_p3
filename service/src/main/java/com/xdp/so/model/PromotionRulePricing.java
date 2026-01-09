package com.xdp.so.model;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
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

    public static PromotionRulePricing of(RequestContext context, PromotionRulePricingDTO request) {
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
                .createDate(new Date())
                .modifiedDate(new Date())
                .build();
    }

    public PromotionRulePricingDTO toDTO(){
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
                .build();
    }
}
