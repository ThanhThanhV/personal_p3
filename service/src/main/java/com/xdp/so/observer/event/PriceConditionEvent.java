package com.xdp.so.observer.event;

import com.xdp.so.model.condition.PromotionRule;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

@Getter
@Setter
public class PriceConditionEvent extends ApplicationEvent {

    private PromotionRule promotionRule;

    public PriceConditionEvent(Object source, PromotionRule promotionRule) {
        super(source);
        this.promotionRule = promotionRule;
    }

}
