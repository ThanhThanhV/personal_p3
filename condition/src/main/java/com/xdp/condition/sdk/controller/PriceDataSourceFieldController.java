package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.service.PriceDataSourceFieldService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("price-data-source-field")
@Tag(name = "PriceDataSourceFieldController", description = "Price Data Source Field Controller")
public class PriceDataSourceFieldController {

    @Autowired
    private PriceDataSourceFieldService service;

    @Operation(summary = "Tạo trường dữ liệu giá")
    @PostMapping
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Create") @RequestBody PriceDataSourceFieldDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật trường dữ liệu giá")
    @PutMapping("/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Update") @RequestBody PriceDataSourceFieldDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy chi tiết trường dữ liệu giá")
    @GetMapping("/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.findById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Vô hiệu hóa trường dữ liệu giá")
    @PatchMapping("/{id}/deactivate")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> deactivate(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.deactivate(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Danh sách trường dữ liệu giá")
    @GetMapping
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getList(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "ID nguồn dữ liệu giá") @RequestParam(required = false) Long priceDataSourceId,
            @Parameter(description = "Tìm theo khóa trường") @RequestParam(required = false) String fieldKey,
            @Parameter(description = "Tìm theo tên trường") @RequestParam(required = false) String fieldName
    ) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("priceDataSourceId", priceDataSourceId);
            if (fieldKey  != null) request.put("fieldKey",  fieldKey);
            if (fieldName != null) request.put("fieldName", fieldName);
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}