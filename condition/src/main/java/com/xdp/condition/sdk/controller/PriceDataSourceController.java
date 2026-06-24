package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.service.PriceDataSourceFieldService;
import com.xdp.condition.sdk.service.PriceDataSourceService;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("price-data-source")
@Tag(name = "PriceDataSourceController", description = "Price Data Source Controller")
public class PriceDataSourceController {

    @Autowired
    private PriceDataSourceService service;

    @Autowired
    private PriceDataSourceFieldService fieldService;

    @Operation(summary = "Tạo nguồn dữ liệu giá")
    @PostMapping
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Create") @RequestBody PriceDataSourceDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật nguồn dữ liệu giá")
    @PutMapping("/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Update") @RequestBody PriceDataSourceDTO request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy chi tiết nguồn dữ liệu giá")
    @GetMapping("/{id}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.findByIdWithFields(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy danh sách trường của nguồn dữ liệu giá")
    @GetMapping("/{id}/field")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getFields(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Lọc trường cơ sở") @RequestParam(required = false) Boolean isBase,
            @Parameter(description = "Lọc trường công thức") @RequestParam(required = false) Boolean isFormula,
            @Parameter(description = "Loại trường") @RequestParam(required = false) String type,
            @Parameter(description = "Tìm theo fieldKey hoặc fieldName nguồn") @RequestParam(required = false) String keyword
    ) {
        try {
            RequestContext context = RequestContext.of(cid, uid);
            java.util.Map<String, Object> request = new HashMap<>();
            request.put("priceDataSourceId", id);
            if (isBase    != null) request.put("isBase",    isBase);
            if (isFormula != null) request.put("isFormula", isFormula);
            if (type      != null) request.put("type",      type);
            if (keyword != null) request.put("keyword", keyword);
            return ResponseUtils.handlerSuccess(fieldService.getList(context, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy tất cả nguồn dữ liệu giá không phân trang")
    @GetMapping("/all")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getAll(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Lọc theo trạng thái: 1 = active, 0 = inactive, mặc định 1") @RequestParam(required = false) Integer status
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getAll(RequestContext.of(cid, uid), status));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Danh sách nguồn dữ liệu giá")
    @GetMapping
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> getList(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Tìm theo sourceCode hoặc sourceName nguồn") @RequestParam(required = false) String keyword,
            @ParameterObject
            @PageableDefault(size = 20, sort = "modifiedDate", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        try {
            Map<String, Object> request = new HashMap<>();
            if (keyword != null) request.put("keyword", keyword);
            return ResponseUtils.handlerSuccess(service.getList(RequestContext.of(cid, uid), request, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }
}