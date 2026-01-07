package com.xdp.so.controller.condition;

import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.service.condition.PromotionRuleService;
import com.xdp.so.utils.ApplicationPermission;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("promotion-rule")
@RequiredArgsConstructor
public class PromotionRuleController {

    @Autowired
    private PromotionRuleService service;

    @PostMapping
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PromotionRuleDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PromotionRuleDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody Map<String, Object> search,
            Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/check")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> check(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody Map<String, Object> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getPriority(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
