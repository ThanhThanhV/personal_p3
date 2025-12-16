package com.xdp.so.observer.event;

import com.xdp.so.model.condition.PriceCondition;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ApplicationEvent;

import java.time.Clock;

@Getter
@Setter
public class PriceConditionEvent extends ApplicationEvent {

    private PriceCondition priceCondition;

    public PriceConditionEvent(Object source, PriceCondition priceCondition) {
        super(source);
        this.priceCondition = priceCondition;
    }

}
