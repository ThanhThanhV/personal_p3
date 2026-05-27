package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.service.RuleItemTransactionConditionService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("rule-item-transaction-condition")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(
        name = "RuleItemTransactionConditionController",
        description = "Rule Item Transaction Condition Controller"
)
public class RuleItemTransactionConditionController {

    RuleItemTransactionConditionService service;

    @Operation(summary = "Tạo điều kiện bậc thang cho rule item")
    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Create") @RequestBody RuleItemTransactionConditionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật điều kiện bậc thang")
    @PutMapping("/update/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Update") @RequestBody RuleItemTransactionConditionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy chi tiết điều kiện bậc thang")
    @GetMapping("/get/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> get(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.get(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy danh sách điều kiện bậc thang theo ref")
    @GetMapping("/by-ref")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getByRef(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Request Param RefType") @RequestParam String refType,
            @Parameter(description = "Request Param RefID") @RequestParam Long refId
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getByRef(RequestContext.of(cid, uid), refType, refId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Xóa điều kiện bậc thang")
    @DeleteMapping("/delete/{id}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> delete(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            service.delete(RequestContext.of(cid, uid), id);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}