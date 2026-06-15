package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PricingFormulaDTO;
import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.condition.sdk.dto.PricingFormulaVersionDTO;
import com.xdp.condition.sdk.service.FormulaService;
import com.xdp.condition.sdk.service.FormulaVariableService;
import com.xdp.condition.sdk.service.FormulaVersionService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("pricing-formula")
public class FormulaController {

    @Autowired
    private FormulaService service;

    @Autowired
    private FormulaVariableService variableService;

    @Autowired
    private FormulaVersionService versionService;

    @PostMapping("/search")
    @ActionMapping(action = Permission.VIEW)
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

    @GetMapping("/get/{id}")
    @ActionMapping(action = Permission.VIEW)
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

    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricingFormulaDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}/history")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getHistory(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getHistory(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/update/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricingFormulaDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Variable endpoints
    // =========================================================================

    @GetMapping("/{formulaCode}/variables")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> listVariables(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(variableService.list(RequestContext.of(cid, uid), formulaCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{formulaCode}/variables/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> createVariable(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @RequestBody PricingFormulaVariableDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(variableService.create(RequestContext.of(cid, uid), formulaCode, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{formulaCode}/variables/{varId}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> updateVariable(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long varId,
            @RequestBody PricingFormulaVariableDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(variableService.update(RequestContext.of(cid, uid), formulaCode, varId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @DeleteMapping("/{formulaCode}/variables/{varId}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> deleteVariable(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long varId
    ) {
        try {
            variableService.delete(RequestContext.of(cid, uid), formulaCode, varId);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Version endpoints
    // =========================================================================

    @GetMapping("/{formulaCode}/versions")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> listVersions(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.list(RequestContext.of(cid, uid), formulaCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{formulaCode}/versions/{versionId}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getVersion(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.getById(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{formulaCode}/versions/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> createVersion(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @RequestBody PricingFormulaVersionDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.create(RequestContext.of(cid, uid), formulaCode, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{formulaCode}/versions/{versionId}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> updateVersion(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId,
            @RequestBody PricingFormulaVersionDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.update(RequestContext.of(cid, uid), formulaCode, versionId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{formulaCode}/versions/{versionId}/activate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> activateVersion(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.activateVersion(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{formulaCode}/versions/{versionId}/clone")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> cloneVersion(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String formulaCode,
            @PathVariable Long versionId
    ) {
        try {
            return ResponseUtils.handlerSuccess(versionService.cloneVersion(RequestContext.of(cid, uid), formulaCode, versionId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
