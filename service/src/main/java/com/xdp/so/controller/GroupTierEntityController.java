package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_so.sdk.dto.GroupTierEntityDTO;
import com.xdp.so.service.condition.GroupTierEntityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/group-tier-entity")
public class GroupTierEntityController {

    @Autowired
    private GroupTierEntityService service;

    @PostMapping("/search")
    @ActionMapping(method = Permission.VIEW)
    public ResponseEntity<?> searchEmployees(
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody Map<String, Object> request
            , Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(service.search(RequestContext.of(cid, uid), request, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/list")
    @ActionMapping(method = Permission.VIEW)
    public ResponseEntity<?> searchEmployees(
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody Map<String, Object> request) {
        try {
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping()
    @ActionMapping(method = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody GroupTierEntityDTO request) {
        try {
            service.create(RequestContext.of(cid, uid), request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/{id}")
    @ActionMapping(method = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody GroupTierEntityDTO request
            , @PathVariable Long id) {
        try {
            service.update(RequestContext.of(cid, uid), id, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }
}
