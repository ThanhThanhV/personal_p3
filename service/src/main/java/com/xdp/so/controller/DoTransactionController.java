package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import com.xdp.scm_so.sdk.dto.request.DoRequest;
import com.xdp.so.cache.DoTransactionCacheService;
import com.xdp.so.dto.request.BaseTransactionRequest;
import com.xdp.so.dto.search.DoTransactionSearch;
import com.xdp.so.service.DoTransactionService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("do-transaction")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "DoTransactionController", description = "Do Transaction Controller")
public class DoTransactionController {

    final DoTransactionService doTransactionService;
    final DoTransactionCacheService doTransactionCacheService;

    @PostMapping("/search")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody DoTransactionSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list-by/for-inv")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByForInv(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody List<BaseTransactionRequest> requests
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getListByForInv(com.xdp.lib.dto.RequestContext.of(cid, uid), requests));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/process-save/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> processSave(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderId") @PathVariable("doHeaderId") Long doHeaderId,
            @Parameter(description = "Payload Request") @Valid @RequestBody TransactionRequest<DoTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.processSave(RequestContext.of(cid, uid), doHeaderId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/update-quantity-inv")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> updateQuantityInv(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @Valid @RequestBody Map<String, Double> updateByMap) {
        try {
            doTransactionService.updateQuantityInv(RequestContext.of(cid, uid), updateByMap);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/by-header/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderID") @PathVariable("doHeaderId") Long doHeaderId,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoTransactionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.create(RequestContext.of(cid, uid), doHeaderId, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoTransactionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @DeleteMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.DELETE)
    public ResponseEntity<?> delete(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id
    ) {
        try {
            doTransactionService.delete(RequestContext.of(cid, uid), id);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/get-by-code/{code}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByCode(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable Code") @PathVariable String code
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByCode(RequestContext.of(cid, uid), code));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/get-by-codes")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByCodes(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Codes") @RequestBody Set<String> codes
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByCodes(RequestContext.of(cid, uid), codes));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/by-header/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByDoHeaderId(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderID") @PathVariable("doHeaderId") Long doHeaderId
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByDoHeaderId(RequestContext.of(cid, uid), doHeaderId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/by-header/{doHeaderCode}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByDoHeaderCode(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderCode") @PathVariable("doHeaderCode") String doHeaderCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByDoHeaderCode(RequestContext.of(cid, uid), doHeaderCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/by-header/list-by")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListBy(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody DoRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionCacheService.getListBy(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
