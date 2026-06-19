package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.condition.sdk.service.FormulaVariableService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("pricing-formula/{formulaCode}/variables")
public class FormulaVariableController {

    @Autowired
    private FormulaVariableService service;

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

    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @RequestBody PricingFormulaVariableDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), formulaCode, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{varId}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long varId,
            @RequestBody PricingFormulaVariableDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), formulaCode, varId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @DeleteMapping("/{varId}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> delete(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long varId
    ) {
        try {
            service.delete(RequestContext.of(cid, uid), formulaCode, varId);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/common-data-sources")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> commonDataSources(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.commonDataSourceFields(RequestContext.of(cid, uid), formulaCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
