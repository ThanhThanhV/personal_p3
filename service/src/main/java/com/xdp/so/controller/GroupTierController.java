package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_so.sdk.dto.GroupTierDTO;
import com.xdp.so.service.condition.GroupTierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("group-tier")
public class GroupTierController {

    @Autowired
    private GroupTierService service;

    @GetMapping(value = {"/{type}/{id}", "/{id}"})
    @ActionMapping(method = Permission.VIEW)
    public ResponseEntity getGroupById(
            @PathVariable(value = "type", required = false) String type,
            @RequestHeader("cid") Long companyId,
            @RequestHeader("uid") String uid,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(service.getById(RequestContext.of(companyId, uid), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/{type}")
    @ActionMapping(method = Permission.CREATE)
    public ResponseEntity createGroup(
            @PathVariable("type") String type,
            @RequestHeader("cid") Long companyId,
            @RequestHeader("uid") String uid,
            @RequestBody GroupTierDTO dto) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(companyId, uid), type, dto));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{type}/{id}")
    @ActionMapping(method = Permission.UPDATE)
    public ResponseEntity updateGroup(
            @PathVariable("type") String type,
            @RequestHeader("cid") Long companyId,
            @RequestHeader("uid") String uid,
            @RequestBody GroupTierDTO dto,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(companyId, uid), type, id, dto));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/{type}/search")
    @ActionMapping(method = Permission.VIEW)
    public ResponseEntity<?> searchGroup(
            @PathVariable("type") String type,
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody Map<String, Object> filter
            , Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(service.search(RequestContext.of(cid, uid), type, filter, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/{type}/get-all")
    @ActionMapping(method = Permission.VIEW)
    public ResponseEntity<?> searchGroup(
            @PathVariable("type") String type,
            @RequestHeader("cid") Long cid
            , @RequestHeader("uid") String uid
            , @RequestBody Map<String, Object> filter) {
        try {
            return ResponseUtils.handlerSuccess(service.getAll(RequestContext.of(cid, uid), type, filter));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }
}
