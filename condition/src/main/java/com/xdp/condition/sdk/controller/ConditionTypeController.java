package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.condition.sdk.service.ConditionTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("condition-type")
public class ConditionTypeController {

    @Autowired
    private ConditionTypeService service;

    @PostMapping
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody ConditionTypeDTO request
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
            @RequestBody ConditionTypeDTO request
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

    @GetMapping("/search")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> search(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid") String uid,
            @RequestParam(name = "search", defaultValue = "#") String search,
            @RequestParam(name = "status", defaultValue = "-1") Integer status,
            @RequestParam(name = "tag", defaultValue = "#") String tag,
            Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.search(RequestContext.of(cid, uid), search,tag, status, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/list")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getList(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(name = "search", defaultValue = "#") String search,
            @RequestParam(name = "status", defaultValue = "-1") Integer status,
            @RequestParam(name = "tag", defaultValue = "#") String tag
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), search,tag,status));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
