package com.xdp.so.controller;

import com.xdp.so.dto.RequestContext;
import com.xdp.so.dto.request.TypeRequest;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.service.SoTypeService;
import com.xdp.so.utils.ApplicationPermission;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.utils.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/purchasing/so-type")
@RequiredArgsConstructor
public class SoTypeController {

    @Autowired
    private SoTypeService soTypeService;

    @PostMapping
    @Operation(summary = "Create new so type")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @Valid @RequestBody TypeRequest request) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.create(RequestContext.of(companyId, requester), request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update so type")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id,
            @Valid @RequestBody TypeRequest request) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.update(RequestContext.of(companyId, requester), id, request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get so type by ID")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.findById(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/search")
    @Operation(summary = "Search so types")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody BasicSearch search,
            Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.getAll(RequestContext.of(companyId, requester), search, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/by-ids")
    @Operation(summary = "Get so types by IDs")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByIds(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody Set<Long> ids) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.findByIds(RequestContext.of(companyId, requester), ids).toList());
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/disable")
    @Operation(summary = "Disable so type")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> disable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.disable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/enable")
    @Operation(summary = "Enable so type")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> enable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.enable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/import")
    @Operation(summary = "Import so types")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> importList(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestParam(defaultValue = "false") boolean forceUpdate,
            @Valid @RequestBody List<TypeRequest> requests) {
        try {
            return ResponseUtils.handlerSuccess(soTypeService.importList(RequestContext.of(companyId, requester), forceUpdate, requests));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }
}

