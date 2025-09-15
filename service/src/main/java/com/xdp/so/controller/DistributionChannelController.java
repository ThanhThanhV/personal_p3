package com.xdp.so.controller;

import com.xdp.so.dto.RequestContext;
import com.xdp.so.dto.request.DistributionChannelRequest;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.service.DistributionChannelService;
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
@RequestMapping("/purchasing/distribution-channel")
@RequiredArgsConstructor
public class DistributionChannelController {

    @Autowired
    private DistributionChannelService distributionChannelService;

    @PostMapping
    @Operation(summary = "Create new distribution channel")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @Valid @RequestBody DistributionChannelRequest request) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.create(RequestContext.of(companyId, requester), request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update distribution channel")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id,
            @Valid @RequestBody DistributionChannelRequest request) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.update(RequestContext.of(companyId, requester), id, request));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get distribution channel by ID")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> getById(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.findById(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/search")
    @Operation(summary = "Search distribution channels")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> search(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody BasicSearch search,
            Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.getAll(RequestContext.of(companyId, requester), search, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Get distribution channels by type")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> getByType(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            Pageable pageable) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.findByType(RequestContext.of(companyId, requester), type, keyword, status, pageable));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/parent/{parentId}")
    @Operation(summary = "Get distribution channels by parent ID")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> getByParentId(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long parentId) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.findByParentId(RequestContext.of(companyId, requester), parentId));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @GetMapping("/type-list/{type}")
    @Operation(summary = "Get distribution channels list by type")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> getListByType(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable String type) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.findByType(RequestContext.of(companyId, requester), type));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/by-ids")
    @Operation(summary = "Get distribution channels by IDs")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> getByIds(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestBody Set<Long> ids) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.findByIds(RequestContext.of(companyId, requester), ids).toList());
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/disable")
    @Operation(summary = "Disable distribution channel")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> disable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.disable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PutMapping("/{id}/enable")
    @Operation(summary = "Enable distribution channel")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> enable(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.enable(RequestContext.of(companyId, requester), id));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }

    @PostMapping("/import")
    @Operation(summary = "Import distribution channels")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> importList(
            @RequestHeader(value = "cid", defaultValue = "0") Long companyId,
            @RequestHeader("uid") String requester,
            @RequestParam String type,
            @RequestParam(defaultValue = "false") boolean forceUpdate,
            @Valid @RequestBody List<DistributionChannelRequest> requests) {
        try {
            return ResponseUtils.handlerSuccess(distributionChannelService.importList(RequestContext.of(companyId, requester), forceUpdate, type, requests));
        } catch (Exception ex) {
            return ResponseUtils.handlerException(ex);
        }
    }
}
