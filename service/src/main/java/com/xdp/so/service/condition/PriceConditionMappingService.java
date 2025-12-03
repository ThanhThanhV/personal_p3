package com.xdp.so.service.condition;

import com.xdp.so.repository.PriceConditionMappingRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PriceConditionMappingService {

    @Autowired
    private PriceConditionMappingRepo repo;
}
