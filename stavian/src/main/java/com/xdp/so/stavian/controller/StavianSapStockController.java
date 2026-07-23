package com.xdp.so.stavian.controller;

import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.stavian.service.StavianSapStockService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// #5.3 — Proxy tồn kho LIVE (GET_STOCK_QUOTATION) cho lot editor màn SO. FE searchSapStock({itemCode,siteCode}) -> đây.
// Trả [{warehouseCode, available, unit, lots:[{lot, available, unit, poCode}]}] (mã lot SAP).
@RestController
@RequestMapping("stavian/sap-stock")
@RequiredArgsConstructor
@Tag(name = "StavianSapStock")
public class StavianSapStockController {

    private final StavianSapStockService service;

    @GetMapping
    public ResponseEntity<?> liveDetail(
            @Parameter(description = "Mã hàng hóa (SAP material)") @RequestParam("itemCode") String itemCode,
            @Parameter(description = "Mã plant (site)") @RequestParam("siteCode") String siteCode,
            @RequestParam(name = "storageLocation", required = false) String storageLocation,
            @RequestParam(name = "lot", required = false) String lot,
            @RequestParam(name = "poCode", required = false) String poCode) {
        try {
            return ResponseUtils.handlerSuccess(service.liveDetail(itemCode, siteCode, storageLocation, lot, poCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}
