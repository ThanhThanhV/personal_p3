package com.xdp.so.controller.condition;

import com.xdp.condition.sdk.dto.RuleActionDTO;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.service.condition.RuleConditionService;
import com.xdp.so.utils.ApplicationPermission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("rule-condition")
public class RuleConditionController {
    @Autowired
    private RuleConditionService service;

    @PostMapping("/reRun")
    @ActionMapping(action = ApplicationPermission.PUBLIC)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestBody Map<String,Object> request
    ) {
        try {
            service.reRunSave(cid, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
