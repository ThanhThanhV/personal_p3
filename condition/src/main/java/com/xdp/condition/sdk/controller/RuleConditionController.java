package com.xdp.condition.sdk.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.condition.sdk.service.RuleConditionService;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Deprecated
@RestController
@RequestMapping("rule-condition")
public class RuleConditionController {
    @Autowired
    private RuleConditionService service;

    @PostMapping("/reRun")
    @ActionMapping(action = Permission.PUBLIC)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestBody Map<String, Object> request
    ) {
        try {
            service.reRunSave(cid, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
