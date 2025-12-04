package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.model.PriceCondition;
import com.xdp.so.repository.PriceConditionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PriceConditionService {

    @Autowired
    private PriceConditionRepo repo;

    public PriceCondition create(RequestContext context, PriceCondition condition) {
        return null;
    }



}
