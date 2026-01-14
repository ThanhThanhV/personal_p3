package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.request.SaleOrgRequest;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.service.SaleOrgService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/org")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SaleOrgController {

    final SaleOrgService saleOrgService;

    @PostMapping
    @Operation(summary = "Create new sale org")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @Valid @RequestBody SaleOrgRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Request") @Valid @RequestBody SaleOrgRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get sale org by ID")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search")
    @Operation(summary = "Search sale orgs")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody BasicSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/get-list/by-user")
    @Operation(summary = "Get List By Users")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByUser(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.getListByUser(RequestContext.of(cid, uid)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/list-by")
    @Operation(summary = "Get List By")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListBy(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.getListBy(RequestContext.of(cid, uid)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getList(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody BasicSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.getList(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/list-base")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getList(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(name = "status", defaultValue = "1") Integer status,
            @RequestParam(name = "type", defaultValue = "#") String type
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.getListBase(RequestContext.of(cid, uid), status, type));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Get sale orgs by type")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByType(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable Type") @PathVariable String type,
            @Parameter(description = "Param Keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "Param Status") @RequestParam(required = false) Integer status,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findByType(RequestContext.of(cid, uid), type, keyword, status, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/by-ids")
    @Operation(summary = "Get sale orgs by IDs")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByIds(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Ids") @RequestBody Set<Long> ids
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.findByIds(RequestContext.of(cid, uid), ids).toList());
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}/disable")
    @Operation(summary = "Disable sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> disable(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.disable(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}/enable")
    @Operation(summary = "Enable sale org")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> enable(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.enable(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/import")
    @Operation(summary = "Import sale orgs")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> importList(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Param Type") @RequestParam String type,
            @Parameter(description = "Param ForceUpdate") @RequestParam(defaultValue = "false") boolean forceUpdate,
            @Parameter(description = "Payload Requests") @Valid @RequestBody List<SaleOrgRequest> requests) {
        try {
            return ResponseUtils.handlerSuccess(saleOrgService.importList(RequestContext.of(cid, uid), forceUpdate, type, requests));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}

