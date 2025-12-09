package com.xdp.so.service.condition;

import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.repository.condition.PriceConditionDetailRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class PriceConditionDetailService {

    @Autowired
    private PriceConditionDetailRepo repo;

    private void saveMapping(PriceCondition priceCondition) {
        Map<String,Object> condition = priceCondition.getCondition();
    }
}
