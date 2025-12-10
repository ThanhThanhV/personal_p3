package com.xdp.so.service.condition;

import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.repository.condition.PriceConditionMappingRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class PriceConditionMappingService {

    @Autowired
    private PriceConditionMappingRepo repo;

    private void saveMapping(PriceCondition priceCondition) {
        Map<String,Object> condition = priceCondition.getConfig();
    }
}
