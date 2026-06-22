package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PricingFormulaVersionDTO;
import com.xdp.condition.sdk.service.FormulaVersionService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("pricing-formula/{formulaCode}/versions")
public class FormulaVersionController {

    @Autowired
    private FormulaVersionService service;

    @GetMapping
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> list(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.list(RequestContext.of(cid, uid), formulaCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{versionId}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getById(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @RequestBody PricingFormulaVersionDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), formulaCode, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{versionId}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId,
            @RequestBody PricingFormulaVersionDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), formulaCode, versionId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{versionId}/activate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> activate(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.activateVersion(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{versionId}/deactivate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> deactivate(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.deactivateVersion(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{versionId}/clone")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> clone(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.cloneVersion(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
