package com.xdp.so.service.condition;

import com.xdp.so.repository.condition.RuleActionRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RuleActionService {

    @Autowired
    private RuleActionRepo repo;
}
