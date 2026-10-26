package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.dto.search.SalesBySalespersonReportSearch;
import com.xdp.so.service.SalesBySalespersonReportService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("report")
@RequiredArgsConstructor
@Tag(name = "SoReportController", description = "Báo cáo bán hàng")
public class SoReportController {

    final SalesBySalespersonReportService salesBySalespersonReportService;

    /** Báo cáo doanh số theo người bán hàng */
    @PostMapping("/sales-by-salesperson")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> salesBySalesperson(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Bộ lọc") @RequestBody SalesBySalespersonReportSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(salesBySalespersonReportService.report(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
