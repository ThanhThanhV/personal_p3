package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.ConditionDTO;
import com.xdp.so.repository.condition.ConditionRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ConditionService {

    @Autowired
    private ConditionRepo repo;

    public ConditionDTO create(RequestContext context, ConditionDTO request) {
        return null;
    }

    public void syncData(RequestContext context, ConditionDTO request) {

    }
}
