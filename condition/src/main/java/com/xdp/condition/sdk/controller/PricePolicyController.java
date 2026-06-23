package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.dto.PricePolicyFullRequestDTO;
import com.xdp.condition.sdk.dto.PricePolicyItemEffectiveDTO;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.dto.search.PricePolicySearch;
import com.xdp.condition.sdk.service.PricePolicyItemEffectiveService;
import com.xdp.condition.sdk.service.PricePolicyPreviewService;
import com.xdp.condition.sdk.service.PricePolicyRuleService;
import com.xdp.condition.sdk.service.PricePolicyService;
import com.xdp.condition.sdk.service.PricePublishRunService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_inv.sdk.dto.request.WorkflowRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("price-policy")
@Tag(name = "Price Policy", description = "Quản lý chính sách giá: tạo, cập nhật, phê duyệt, publish và preview")
public class PricePolicyController {

    @Autowired
    private PricePolicyService service;

    @Autowired
    private PricePolicyRuleService ruleService;

    @Autowired
    private PricePolicyPreviewService previewService;

    @Autowired
    private PricePublishRunService publishRunService;

    @Autowired
    private PricePolicyItemEffectiveService itemEffectiveService;

    // =========================================================================
    // General (Tab 1)
    // =========================================================================

    @Operation(summary = "Lấy chi tiết chính sách giá theo ID")
    @GetMapping("/get/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getById(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Tìm kiếm / phân trang danh sách chính sách giá")
    @PostMapping("/list")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> list(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicySearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.list(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Tạo mới chính sách giá (chỉ Tab 1 — thông tin chung)")
    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @RequestHeader(name = "cid") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicyDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật chính sách giá (chỉ Tab 1)")
    @PutMapping("/update/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Xóa mềm chính sách giá (status = 0)")
    @DeleteMapping("/delete/{id}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> delete(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            service.delete(RequestContext.of(cid, uid), id);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Gửi duyệt (legacy) — dùng start-request thay thế")
    @PutMapping("/submit/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> submit(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.submit(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Phê duyệt (legacy) — dùng finish-request thay thế")
    @PutMapping("/approve/{id}")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> approve(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.approve(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Re-publish: chạy lại publish cho policy đã APPROVED")
    @PostMapping("/{id}/re-publish")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> rePublish(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.publish(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Từ chối phê duyệt (legacy)")
    @PutMapping("/reject/{id}")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> reject(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.reject(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Conditions (Tab 2)
    // =========================================================================

    @Operation(summary = "Lấy cây điều kiện của chính sách")
    @GetMapping("/{id}/conditions")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getConditions(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getConditions(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Rule (Tab 3)
    // =========================================================================

    @Operation(summary = "Lấy nguyên tắc tính giá của chính sách")
    @GetMapping("/{id}/rule")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getRule(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(ruleService.getRule(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lưu nguyên tắc tính giá")
    @PostMapping("/{id}/rule")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> saveRule(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyRuleDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(ruleService.saveRule(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Full save (Tab 1 + Tab 2 + Tab 3 + Tab 4 trong 1 request)
    // =========================================================================

    @Operation(summary = "Tạo mới toàn bộ policy (Tab 1+2+3+4) trong 1 request")
    @PostMapping("/create-full")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> createFull(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody PricePolicyFullRequestDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.createFull(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật toàn bộ policy DRAFT (Tab 1+2+3+4) trong 1 request")
    @PutMapping("/{id}/update-full")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> updateFull(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyFullRequestDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.updateFull(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Item Effective (Tab 4 — Hiệu lực hàng hóa)
    // =========================================================================

    @Operation(summary = "Lấy danh sách cấu hình hiệu lực hàng hóa của policy")
    @GetMapping("/{id}/item-effectives")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> listItemEffectives(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(itemEffectiveService.list(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Thêm hoặc cập nhật 1 dòng cấu hình hiệu lực hàng hóa")
    @PostMapping("/{id}/item-effectives")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> saveItemEffective(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody PricePolicyItemEffectiveDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(itemEffectiveService.save(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Xóa mềm 1 dòng cấu hình hiệu lực hàng hóa")
    @DeleteMapping("/{id}/item-effectives/{effectiveId}")
    @ActionMapping(action = Permission.DELETE)
    public ResponseEntity<?> deleteItemEffective(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @PathVariable Long effectiveId
    ) {
        try {
            itemEffectiveService.deleteOne(RequestContext.of(cid, uid), effectiveId);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Preview (Tab 5)
    // =========================================================================

    @Operation(summary = "Preview giá: tính thử giá cho tất cả item theo điều kiện + nguyên tắc hiện tại")
    @PostMapping("/{id}/preview")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> preview(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(
                previewService.preview(RequestContext.of(cid, uid), id)
            );
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lưu cây điều kiện")
    @PostMapping("/{id}/conditions")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> saveConditions(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id,
            @RequestBody Map<String, Object> conditionTree
    ) {
        try {
            service.saveConditions(RequestContext.of(cid, uid), id, conditionTree);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Workflow
    // =========================================================================

    @Operation(summary = "Gửi yêu cầu phê duyệt qua XDP Workflow (DRAFT → PENDING_APPROVE)")
    @PutMapping("/start-request/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE})
    public ResponseEntity<?> startRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestHeader(name = "Accept-Language", defaultValue = "vi") String locale,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.startRequest(RequestContext.of(cid, uid, locale), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Callback từ XDP Workflow khi phê duyệt hoàn thành")
    @PostMapping("/finish-request")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> finishRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(required = false) Integer status,
            @RequestBody WorkflowRequest request
    ) {
        try {
            service.finishRequest(RequestContext.of(cid, uid), status, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Hủy yêu cầu phê duyệt đang chờ")
    @PutMapping("/cancel-request")
    @ActionMapping(action = {Permission.CANCEL, Permission.ADMIN})
    public ResponseEntity<?> cancelRequest(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam(required = false) Integer status,
            @RequestBody WorkflowRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.cancelRequest(RequestContext.of(cid, uid), status, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // =========================================================================
    // Approve & Publish
    // =========================================================================

    @Operation(summary = "Approve & Publish: tính giá và ghi vào item_price")
    @PostMapping("/{id}/publish")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    public ResponseEntity<?> publish(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.publish(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy danh sách publish run của policy")
    @GetMapping("/{id}/publish-runs")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getPublishRuns(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.getRunsByPolicy(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy danh sách dòng kết quả của 1 publish run")
    @GetMapping("/publish-runs/{runCode}/lines")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getPublishRunLines(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @PathVariable String runCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(publishRunService.getLinesByRunCode(RequestContext.of(cid, uid), runCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Đếm số policy đang chờ phê duyệt (badge trên menu)")
    @GetMapping("/count-task")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> countTask(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.countTask(RequestContext.of(cid, uid)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
