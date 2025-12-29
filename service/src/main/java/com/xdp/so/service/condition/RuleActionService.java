package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.RuleActionDTO;
import com.xdp.so.model.condition.RuleAction;
import com.xdp.so.repository.condition.RuleActionRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RuleActionService {

    @Autowired
    private RuleActionRepo repo;

    public RuleActionDTO create(RequestContext context, RuleActionDTO request) {
        return null;
    }

    private void valid(RequestContext context, Long id, RuleActionDTO request) {

    }
}
