package com.xdp.so.stavian.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.stavian.dto.request.StaSoHeaderExtRequest;
import com.xdp.so.stavian.dto.response.StaSoHeaderExtResponse;
import com.xdp.so.stavian.service.StaSoHeaderExtService;
import com.xdp.so.stavian.utils.StavianPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * VÍ DỤ MẪU controller cho module stavian. Path prefix "/stavian" để tách rõ khỏi
 * API của module service khi cả 2 cùng chạy trong 1 ứng dụng Spring Boot
 * (service module include stavian như 1 dependency, Spring component scan sẽ
 * thấy luôn @RestController này nếu base-package quét đúng com.xdp.so).
 */
@RestController
@RequestMapping("/stavian/so-header-ext")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoHeaderExtController {

    final StaSoHeaderExtService service;

    @PostMapping("/{soHeaderId}")
    @Operation(summary = "Tạo Stavian extension cho 1 SoHeader")
    @ActionMapping(action = StavianPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Id của SoHeader (Core)") @PathVariable Long soHeaderId,
            @Parameter(description = "Payload Request") @Valid @RequestBody StaSoHeaderExtRequest request
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            return ResponseUtils.handlerSuccess(
                    StaSoHeaderExtResponse.of(service.create(context, soHeaderId, request)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật Stavian extension")
    @ActionMapping(action = StavianPermission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Request") @Valid @RequestBody StaSoHeaderExtRequest request
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            return ResponseUtils.handlerSuccess(
                    StaSoHeaderExtResponse.of(service.update(context, id, request)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy Stavian extension theo ID")
    @ActionMapping(action = StavianPermission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            return ResponseUtils.handlerSuccess(
                    StaSoHeaderExtResponse.of(service.findById(context, id)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/by-so-header/{soHeaderId}")
    @Operation(summary = "Lấy Stavian extension theo SoHeader ID (Core)")
    @ActionMapping(action = StavianPermission.VIEW)
    public ResponseEntity<?> getBySoHeaderId(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Id của SoHeader (Core)") @PathVariable Long soHeaderId
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            return ResponseUtils.handlerSuccess(
                    StaSoHeaderExtResponse.of(service.findBySoHeaderId(context, soHeaderId)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
