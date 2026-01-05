package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.RuleActionDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
public class RuleAction extends PersistableEntity<Long> {
    @Id
    private Long id;
    private Long promotionRuleId;
    private String type; // all,group,item
//    @Column(columnDefinition = "text")
//    @Convert(converter = HashMapConverter.class)
//    private Map<String, Object> configs;
    @Column(columnDefinition = "text")
    private String description;
    private String discountType;
    private BigDecimal discountValue;
    private String itemGroup;
    private Long ItemPriceId;

    public static RuleAction of(RequestContext context, RuleActionDTO request) {
        return RuleAction.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .promotionRuleId(request.getPromotionRuleId())
                .type(request.getType())
                .description(request.getDescription())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .itemGroup(request.getItemGroup())
                .ItemPriceId(request.getItemPriceId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .createDate(new Date())
                .modifiedDate(new Date())
                .build();
    }

    public RuleActionDTO toDTO(){
        return RuleActionDTO.builder()
                .id(getId())
                .promotionRuleId(getPromotionRuleId())
                .type(getType())
                .description(getDescription())
                .discountType(getDiscountType())
                .discountValue(getDiscountValue())
                .itemGroup(getItemGroup())
                .ItemPriceId(getItemPriceId())
                .companyId(getCompanyId())
                .createBy(getCreateBy())
                .createDate(getCreateDate())
                .updateBy(getUpdateBy())
                .modifiedDate(getModifiedDate())
                .build();
    }
}
