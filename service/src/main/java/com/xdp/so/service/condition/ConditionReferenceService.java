package com.xdp.so.service.condition;

import com.xdp.so.repository.condition.ConditionReferenceRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ConditionReferenceService {

    @Autowired
    private ConditionReferenceRepo repo;
}
