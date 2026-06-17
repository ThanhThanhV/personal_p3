package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.dto.PricePolicyFullRequestDTO;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.dto.search.PricePolicySearch;
import com.xdp.condition.sdk.service.PricePolicyPreviewService;
import com.xdp.condition.sdk.service.PricePolicyRuleService;
import com.xdp.condition.sdk.service.PricePolicyService;
import com.xdp.condition.sdk.service.PricePublishRunService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_inv.sdk.dto.request.WorkflowRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("price-policy")
public class PricePolicyController {

    @Autowired
    private PricePolicyService service;

    @Autowired
    private PricePolicyRuleService ruleService;

    @Autowired
    private PricePolicyPreviewService previewService;

    @Autowired
    private PricePublishRunService publishRunService;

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

    @PostMapping("/list")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> list(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicySearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.list(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicyDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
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
            @RequestBody PricePolicyDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @DeleteMapping("/delete/{id}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> delete(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            service.delete(RequestContext.of(cid, uid), id);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/submit/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> submit(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.submit(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/approve/{id}")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> approve(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.approve(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{id}/re-publish")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> rePublish(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.publish(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/reject/{id}")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> reject(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.reject(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Conditions (Tab 2)
    // -------------------------------------------------------------------------

    @GetMapping("/{id}/conditions")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getConditions(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getConditions(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Rule (Tab 3)
    // -------------------------------------------------------------------------

    @GetMapping("/{id}/rule")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getRule(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(ruleService.getRule(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{id}/rule")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> saveRule(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyRuleDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(ruleService.saveRule(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Full save (Tab 1 + Tab 2 + Tab 3 trong 1 request)
    // -------------------------------------------------------------------------

    @PostMapping("/create-full")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> createFull(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicyFullRequestDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.createFull(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}/update-full")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> updateFull(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyFullRequestDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.updateFull(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Preview (Tab 4)
    // -------------------------------------------------------------------------

    @PostMapping("/{id}/preview")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> preview(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(
                previewService.preview(RequestContext.of(cid, uid), id)
            );
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/{id}/conditions")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> saveConditions(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody Map<String, Object> conditionTree
    ) {
        try {
            service.saveConditions(RequestContext.of(cid, uid), id, conditionTree);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Workflow (Tab 6)
    // -------------------------------------------------------------------------

    @PutMapping("/start-request/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> startRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestHeader(name = "Accept-Language", defaultValue = "vi") String locale,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.startRequest(RequestContext.of(cid, uid, locale), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/finish-request")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> finishRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam Integer status,
            @RequestBody WorkflowRequest request
    ) {
        try {
            service.finishRequest(RequestContext.of(cid, uid), status, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/cancel-request")
    @ActionMapping(action = {Permission.CANCEL, Permission.ADMIN})
    public ResponseEntity<?> cancelRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(required = false) Integer status,
            @RequestBody WorkflowRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.cancelRequest(RequestContext.of(cid, uid), status, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Approve & Publish (Tab 5)
    // -------------------------------------------------------------------------

    @PostMapping("/{id}/publish")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> publish(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.publish(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}/publish-runs")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getPublishRuns(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.getRunsByPolicy(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/publish-runs/{runCode}/lines")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getPublishRunLines(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String runCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.getLinesByRunCode(RequestContext.of(cid, uid), runCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/count-task")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> countTask(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.countTask(RequestContext.of(cid, uid)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
