package com.xdp.so.stavian.controller;

import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.stavian.service.StavianCreditUsageService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// TASK-006242 (FR-013) — Endpoint tính Hạn mức đã sử dụng cho form Account (KH) phía CRM V3.
// Prefix /stavian/... theo convention module Gradle stavian/ (client-customisation).
@RestController
@RequestMapping("stavian/credit-usage")
@RequiredArgsConstructor
@Tag(name = "StavianCreditUsage")
public class StavianCreditUsageController {

    private final StavianCreditUsageService service;

    @GetMapping
    public ResponseEntity<?> getByCustomer(
            @Parameter(description = "Company id") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "SAP customer code (Account.sapBpCode)") @RequestParam("customerCode") String customerCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.computeForCustomer(cid, customerCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
