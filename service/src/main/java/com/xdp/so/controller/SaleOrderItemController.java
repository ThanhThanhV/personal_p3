/*
package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.MapUtils;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.scm_so.sdk.dto.SaleOrderItemDTO;
import com.xdp.so.service.SaleOrderItemService;
import com.xdp.so.utils.ApplicationPermission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/sale-order-item")
public class SaleOrderItemController {

    @Autowired
    private SaleOrderItemService service;

    @PostMapping("/list")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody Map<String, Object> search) {
        try {
            Long saleOrderId = MapUtils.getLong(search, "saleOrderId");
            if (saleOrderId == null) throw new IllegalArgumentException("saleOrderId is required");
            return ResponseUtils.handlerSuccess(service.findBySaleOrderId(RequestContext.of(cid, uid), saleOrderId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping()
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody SaleOrderItemDTO request) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody SaleOrderItemDTO request) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @DeleteMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> delete(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody SaleOrderItemDTO request) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
*/
