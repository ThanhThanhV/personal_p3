package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.so.service.PromotionRuleServiceExtend;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Map;

@Deprecated
@RestController
@RequestMapping("promotion-rule")
@RequiredArgsConstructor
public class PromotionRuleControllerExtend {

    @Autowired
    private PromotionRuleServiceExtend service;

    @PostMapping("/priority")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getByPriority(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody Map<String, Object> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(new ArrayList<>(service.getPromotionRule(RequestContext.of(cid, uid), request).values()));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
