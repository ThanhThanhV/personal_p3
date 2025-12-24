package com.xdp.so.controller.condition;

import com.xdp.so.service.condition.ConditionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("condition")
public class ConditionController {

    @Autowired
    private ConditionService conditionService;
}
