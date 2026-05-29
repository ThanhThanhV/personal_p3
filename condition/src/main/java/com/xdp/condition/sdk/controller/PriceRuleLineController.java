package com.xdp.condition.sdk.controller;

import com.xdp.condition.sdk.dto.PriceRuleLineDTO;
import com.xdp.condition.sdk.dto.import_data.PriceRuleLineImportDTO;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.service.PriceRuleLineService;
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
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("price-rule-item")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "PriceRuleLineController", description = "Price Rule Line Controller")
public class PriceRuleLineController {

    PriceRuleLineService service;

    @Operation(summary = "Tạo dòng bảng giá")
    @PostMapping("/create")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Create") @RequestBody PriceRuleLineDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.create(RequestContext.of(cid, uid), dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Cập nhật dòng bảng giá")
    @PutMapping("/update/{id}")
    @ActionMapping(action = Permission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id,
            @Parameter(description = "Payload Update") @RequestBody PriceRuleLineDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Lấy chi tiết dòng bảng giá")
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

    @Operation(summary = "Tìm kiếm dòng bảng giá")
    @PostMapping("/search/{priceRuleId}")
    @ActionMapping(action = Permission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable Price Rule ID") @PathVariable Long priceRuleId,
            @Parameter(description = "Payload Search") @RequestBody(required = false) RuleItemSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.search(RequestContext.of(cid, uid), priceRuleId, search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Import nhiều dòng bảng giá")
    @PostMapping("/import/{priceRuleId}")
    @ActionMapping(action = Permission.CREATE)
    public ResponseEntity<?> importItems(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable Price Rule ID") @PathVariable Long priceRuleId,
            @Parameter(description = "Payload DTOs") @RequestBody List<PriceRuleLineImportDTO> DTOs
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.importItems(RequestContext.of(cid, uid), priceRuleId, DTOs));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Xóa dòng bảng giá")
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