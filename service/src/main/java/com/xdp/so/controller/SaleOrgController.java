package com.xdp.so.controller;

import com.xdp.so.dto.RequestContext;
import com.xdp.so.dto.request.SaleOrgRequest;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.service.SaleOrgService;
import com.xdp.so.utils.ApplicationPermission;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.utils.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/purchasing/sale-org")
@RequiredArgsConstructor
public class SaleOrgController {

    @Autowired
    private SaleOrgService saleOrgService;

    @PostMapping
    @Operation(summary = "Create new sale org")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @Valid @RequestBody SaleOrgRequest request) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.create(RequestContext.of(companyId, requester), request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id,
            @Valid @RequestBody SaleOrgRequest request) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.update(RequestContext.of(companyId, requester), id, request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get sale org by ID")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findById(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/search")
    @Operation(summary = "Search sale orgs")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody BasicSearch search,
            Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.getAll(RequestContext.of(companyId, requester), search, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Get sale orgs by type")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByType(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findByType(RequestContext.of(companyId, requester), type, keyword, status, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/by-ids")
    @Operation(summary = "Get sale orgs by IDs")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByIds(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody Set<Long> ids) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findByIds(RequestContext.of(companyId, requester), ids).toList());
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/disable")
    @Operation(summary = "Disable sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> disable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.disable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/enable")
    @Operation(summary = "Enable sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> enable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.enable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/import")
    @Operation(summary = "Import sale orgs")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> importList(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestParam String type,
            @RequestParam(defaultValue = "false") boolean forceUpdate,
            @Valid @RequestBody List<SaleOrgRequest> requests) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.importList(RequestContext.of(companyId, requester), forceUpdate, type, requests));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }
}

