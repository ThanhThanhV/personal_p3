package com.xdp.so.controller;

import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.dto.response.CreditUsageDTO;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoPaymentRepo;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

// Cấp dữ liệu hạn mức đã sử dụng cho md-service-v3 (form Hạn mức tín dụng Account, Stavian).
@RestController
@RequestMapping("public/credit-usage")
@Tag(name = "CreditUsageController")
public class CreditUsageController {

    private final SoHeaderRepo soHeaderRepo;
    private final SoPaymentRepo soPaymentRepo;

    public CreditUsageController(SoHeaderRepo soHeaderRepo, SoPaymentRepo soPaymentRepo) {
        this.soHeaderRepo = soHeaderRepo;
        this.soPaymentRepo = soPaymentRepo;
    }

    @GetMapping
    public ResponseEntity<?> getByCustomer(
            @Parameter(description = "Company id") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "SAP customer code") @RequestParam("customerCode") String customerCode
    ) {
        try {
            BigDecimal approved = soHeaderRepo.sumApprovedTotalByCustomer(cid, customerCode);
            BigDecimal paid = soPaymentRepo.sumPaidByCustomer(cid, customerCode);
            if (approved == null) approved = BigDecimal.ZERO;
            if (paid == null) paid = BigDecimal.ZERO;
            CreditUsageDTO body = CreditUsageDTO.builder()
                    .customerCode(customerCode)
                    .approvedTotal(approved)
                    .paidTotal(paid)
                    .usedCredit(approved.subtract(paid))
                    .build();
            return ResponseUtils.handlerSuccess(body);
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
