package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceRuleDTO;
import com.xdp.condition.sdk.dto.request.PriceRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.PriceRuleMatchRequest;
import com.xdp.condition.sdk.dto.search.RuleTreeSearch;
import com.xdp.condition.sdk.service.PriceRuleService;
import com.xdp.condition.sdk.service.RuleConditionUsageService;
import com.xdp.condition.sdk.utils.ConditionConstants;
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
@RequestMapping("price-rule")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "PriceRuleController", description = "Price Rule Controller")
public class PriceRuleController {

    final PriceRuleService service;
    final RuleConditionUsageService ruleConditionUsageService;

    @Operation(summary = "Danh sách bảng giá dạng flat tree")
    @PostMapping("/list-tree")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> listTree(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody(required = false) RuleTreeSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.listTree(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Tạo bảng giá")
    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Create") @RequestBody PriceRuleDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật bảng giá")
    @PutMapping("/update/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Update") @RequestBody PriceRuleDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy chi tiết bảng giá")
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

    @Operation(summary = "Xóa bảng giá")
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

    @Operation(summary = "Lấy danh sách condition key đã dùng của bảng giá")
    @GetMapping("/used-condition-keys/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getUsedConditionKeys(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(
                    ruleConditionUsageService.getUsedKeys(
                            RequestContext.of(cid, uid),
                            ConditionConstants.REF_PRICE_RULE,
                            id
                    )
            );
        } catch (Exception e) {
            log.error("Get price rule used condition keys error id={}", id, e);
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Match bảng giá theo điều kiện động")
    @PostMapping("/match")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> match(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody PriceRuleMatchRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.match(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Tính bảng giá cho danh sách hàng hóa")
    @PostMapping("/apply-items")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> applyItems(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody PriceRuleApplyItemsRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.applyItems(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}