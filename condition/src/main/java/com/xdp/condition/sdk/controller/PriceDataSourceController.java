package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.service.PriceDataSourceFieldService;
import com.xdp.condition.sdk.service.PriceDataSourceService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("price-data-source")
public class PriceDataSourceController {

    @Autowired
    private PriceDataSourceService service;

    @Autowired
    private PriceDataSourceFieldService fieldService;

    @PostMapping
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PriceDataSourceDTO request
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
            @RequestBody PriceDataSourceDTO request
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
            RequestContext context = RequestContext.of(cid, uid);
            Map<String, Object> fieldRequest = new HashMap<>();
            fieldRequest.put("priceDataSourceId", id);
            Map<String, Object> result = new HashMap<>();
            result.put("source", service.findById(context, id));
            result.put("fields", fieldService.getList(context, fieldRequest));
            return ResponseUtils.handlerSuccess(result);
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}/field")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getFields(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestParam(required = false) Boolean isBase,
            @RequestParam(required = false) Boolean isFormula,
            @RequestParam(required = false) String type
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            java.util.Map<String, Object> request = new HashMap<>();
            request.put("priceDataSourceId", id);
            if (isBase    != null) request.put("isBase",    isBase);
            if (isFormula != null) request.put("isFormula", isFormula);
            if (type      != null) request.put("type",      type);
            return ResponseUtils.handlerSuccess(fieldService.getList(context, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getList(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(required = false) Integer status
    ) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("status", status);
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
