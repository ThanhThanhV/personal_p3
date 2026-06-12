package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceConditionTypeDTO;
import com.xdp.condition.sdk.service.PriceConditionTypeService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("price-condition-type")
public class PriceConditionTypeController {

    @Autowired
    private PriceConditionTypeService service;

    @PostMapping
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PriceConditionTypeDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PriceConditionTypeDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.findById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getList(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String appType
    ) {
        try {
            Map<String, Object> request = new java.util.HashMap<>();
            request.put("status", status);
            request.put("appType", appType);
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{id}/activate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> saveAndActivate(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PriceConditionTypeDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.saveAndActivate(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/activate")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> createAndActivate(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PriceConditionTypeDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.saveAndActivate(RequestContext.of(cid, uid), -1L, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PatchMapping("/{id}/deactivate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> deactivate(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.deactivate(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
