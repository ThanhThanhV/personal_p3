package com.xdp.so.service.condition;

import com.xdp.so.repository.condition.PriceConditionCustomerRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PriceConditionCustomerService {

    @Autowired
    private PriceConditionCustomerRepo repo;
}
