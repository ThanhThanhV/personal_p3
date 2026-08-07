package com.xdp.so.controller;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.service.SoFromBidService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// #7 — Tạo SO từ BID (Quote). Nút "Tạo SO từ BID" trên màn Báo giá (ui-crm-v3) gọi endpoint này.
// syncToSap=false → SO nháp (NEW, #7.2); true → duyệt + đẩy SAP ngay (APPROVED, #7.3).
@RestController
@RequestMapping("/so-header")
@RequiredArgsConstructor
@Tag(name = "SoFromBid")
public class SoFromBidController {

    private final SoFromBidService service;

    @PostMapping("/create-from-bid")
    public ResponseEntity<?> createFromBid(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam("bidId") Long bidId,
            @RequestParam(value = "syncToSap", defaultValue = "false") boolean syncToSap) {
        try {
            return ResponseUtils.handlerSuccess(service.createFromBid(RequestContext.of(cid, uid), bidId, syncToSap));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    // SO TỪ PAKD (mới): dòng hàng lấy từ business_plan_revenue; header thương mại từ Quote gắn PAKD.
    @PostMapping("/create-from-pakd")
    public ResponseEntity<?> createFromPakd(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestParam("businessPlanId") Long businessPlanId,
            @RequestParam(value = "syncToSap", defaultValue = "false") boolean syncToSap,
            @RequestBody(required = false) List<Long> productIds) {
        try {
            // #14: productIds = hàng hóa người dùng chọn (checkbox); null/rỗng = lấy tất cả dòng PAKD.
            Set<Long> selected = (productIds == null || productIds.isEmpty()) ? null : new HashSet<>(productIds);
            return ResponseUtils.handlerSuccess(service.createFromPakd(RequestContext.of(cid, uid), businessPlanId, syncToSap, selected));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
