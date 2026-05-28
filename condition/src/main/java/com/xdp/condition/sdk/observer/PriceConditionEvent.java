package com.xdp.condition.sdk.observer;

import com.xdp.condition.sdk.model.PromotionRule;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

@Deprecated
@Getter
@Setter
public class PriceConditionEvent extends ApplicationEvent {

    private PromotionRule promotionRule;

    public PriceConditionEvent(Object source, PromotionRule promotionRule) {
        super(source);
        this.promotionRule = promotionRule;
    }

}
