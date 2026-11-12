package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.dto.request.RefUsageRequest;
import com.xdp.so.dto.response.DoGiUsageValidationResponse;
import com.xdp.so.service.DoGiRefUsageService;
import com.xdp.so.service.DoInvoiceRefUsageService;
import com.xdp.so.service.RefUsageService;
import com.xdp.so.service.RefUsageSoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("ref-usage")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "RefUsageController", description = "Ref Usage Controller")
public class RefUsageController {

    final RefUsageService<BaseTransactionDTO, BaseTransactionDTO> service;
    final RefUsageSoService otherService;
    final DoGiRefUsageService doGiUsageService;
    final DoInvoiceRefUsageService doInvoiceRefUsageService;

    /** Kho kiểm toàn batch khi lưu/gửi duyệt; không ghi ref_usage tại bước này. */
    @Operation(summary = "Kiểm tra số lượng tham chiếu DO → GI",
            description = "Dùng khi lưu/gửi duyệt GI. Kiểm DO đã duyệt, cặp item/site/kho với SO nếu có và tổng "
                    + "lượng chưa dùng; không ghi usage, không giữ hàng. Truyền cả các GI nháp/pending liên "
                    + "quan trong cùng batch để đối soát lượng. Quantity đầu vào theo unit của GI; data trả "
                    + "quantity/unit theo DO và baseQuantity/baseUnit theo đơn vị gốc.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Snapshot các cặp DO–GI đã chuẩn hóa",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DoGiUsageValidationResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Batch không hợp lệ, sai nguồn hoặc lượng vượt/khác snapshot; đọc message",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class)))
    })
    @PostMapping("/inventory/validate")
    @ActionMapping(action = {Permission.ADMIN, Permission.VIEW})
    ResponseEntity<?> validateDoGiUsages(
            @Parameter(description = "Tenant/company của toàn batch", required = true)
            @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Người thực hiện; mặc định system")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "1–10000 cặp DO–GI, không trùng business key. sourceType=DO, targetType=INV-GI. "
                            + "targetItemCode là định danh hàng hóa liên service; "
                            + "không dùng ID hàng hóa Kho để đối chiếu SO.",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(minItems = 1, maxItems = 10000,
                                    schema = @Schema(implementation = RefUsageSoDTO.class)),
                            examples = @ExampleObject(value = """
                                    [{"sourceType":"DO","sourceCode":"DO-001","sourceTransId":698983343651841,
                                      "targetType":"INV-GI","targetCode":"GI-001","targetTransId":800001,
                                      "targetItemCode":"HH-001","quantity":10,"unit":"PCS",
                                      "baseQuantity":10,"baseUnit":"PCS"}]
                                    """)))
            @RequestBody List<RefUsageSoDTO> requests
    ) {
        try {
            List<RefUsageSoDTO> checked = doGiUsageService.validateDoGiUsages(RequestContext.of(cid, uid), requests);
            return ResponseUtils.handlerSuccess(checked);
        } catch (Exception exception) {
            return ResponseUtils.handlerException(exception);
        }
    }

    /** Kho gọi cuối ghi sổ; service giữ khóa DO và ghi lượng tuyệt đối để retry không cộng lặp. */
    @Operation(summary = "Ghi nhận lượng DO đã dùng bởi GI",
            description = "Kho gọi cuối transaction phê duyệt GI, sau khi kiểm tồn và phần giữ SO. Khóa các dòng "
                    + "DO theo batch rồi kiểm lại trước khi ghi usage. Cùng cặp nguồn/đích và cùng lượng là "
                    + "retry không cộng lặp; đổi lượng của cặp đã ghi bị từ chối. Không tạo allocation DO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã ghi toàn bộ batch; không có data",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Batch không hợp lệ, sai nguồn hoặc lượng vượt/khác snapshot; đọc message",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class)))
    })
    @PostMapping("/inventory/record")
    @ActionMapping(action = {Permission.ADMIN, Permission.CREATE, Permission.UPDATE})
    ResponseEntity<?> recordDoGiUsages(
            @Parameter(description = "Tenant/company của toàn batch", required = true)
            @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Người thực hiện; mặc định system")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "1–10000 cặp DO–GI, không trùng business key. sourceType=DO, targetType=INV-GI. "
                            + "targetItemCode là định danh hàng hóa liên service; "
                            + "không dùng ID hàng hóa Kho để đối chiếu SO.",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(minItems = 1, maxItems = 10000,
                                    schema = @Schema(implementation = RefUsageSoDTO.class)),
                            examples = @ExampleObject(value = """
                                    [{"sourceType":"DO","sourceCode":"DO-001","sourceTransId":698983343651841,
                                      "targetType":"INV-GI","targetCode":"GI-001","targetTransId":800001,
                                      "targetItemCode":"HH-001","quantity":10,"unit":"PCS",
                                      "baseQuantity":10,"baseUnit":"PCS"}]
                                    """)))
            @RequestBody List<RefUsageSoDTO> requests
    ) {
        try {
            doGiUsageService.recordDoGiUsages(RequestContext.of(cid, uid), requests);
            return ResponseUtils.handlerSuccess();
        } catch (Exception exception) {
            return ResponseUtils.handlerException(exception);
        }
    }

    /** Bù đúng snapshot sau rollback Kho; không phải API tùy ý giảm lượng DO đã dùng. */
    @Operation(summary = "Bù usage DO–GI sau rollback Kho",
            description = "Chỉ gọi khi xác định transaction Kho đã rollback sau record. Gửi đúng snapshot đã "
                    + "validate/record gồm baseQuantity/baseUnit. Chỉ hoàn các cặp và lượng khớp chính xác, "
                    + "không ảnh hưởng GI khác; gọi lặp không trừ thêm. Không nhả giữ SO và không dùng thay "
                    + "nghiệp vụ hủy GI đã ghi sổ.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Đã hoàn snapshot hoặc snapshot đã được hoàn; không có data",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Batch không hợp lệ, sai nguồn hoặc lượng vượt/khác snapshot; đọc message",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BaseResponse.class)))
    })
    @PutMapping("/inventory/release")
    @ActionMapping(action = {Permission.ADMIN, Permission.UPDATE})
    ResponseEntity<?> releaseDoGiUsages(
            @Parameter(description = "Tenant/company của toàn batch", required = true)
            @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Người thực hiện; mặc định system")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "1–10000 cặp DO–GI, không trùng business key. sourceType=DO, targetType=INV-GI. "
                            + "targetItemCode là định danh hàng hóa liên service; "
                            + "không dùng ID hàng hóa Kho để đối chiếu SO.",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(minItems = 1, maxItems = 10000,
                                    schema = @Schema(implementation = RefUsageSoDTO.class)),
                            examples = @ExampleObject(value = """
                                    [{"sourceType":"DO","sourceCode":"DO-001","sourceTransId":698983343651841,
                                      "targetType":"INV-GI","targetCode":"GI-001","targetTransId":800001,
                                      "targetItemCode":"HH-001","quantity":10,"unit":"PCS",
                                      "baseQuantity":10,"baseUnit":"PCS"}]
                                    """)))
            @RequestBody List<RefUsageSoDTO> requests
    ) {
        try {
            doGiUsageService.releaseDoGiUsages(RequestContext.of(cid, uid), requests);
            return ResponseUtils.handlerSuccess();
        } catch (Exception exception) {
            return ResponseUtils.handlerException(exception);
        }
    }

    /** Ghi nhận số lượng tham chiếu khi Hóa đơn bán hàng kéo DO */
    @Operation(summary = "Ghi nhận tham chiếu DO → AR-INVOICE",
            description = "Dùng khi lưu Hóa đơn bán hàng tham chiếu DO. Ghi nhận hoặc cập nhật ref_usage.")
    @PostMapping("/invoice/record")
    @ActionMapping(action = {Permission.ADMIN, Permission.CREATE, Permission.UPDATE})
    ResponseEntity<?> recordDoInvoiceUsages(
            @Parameter(description = "Tenant/company", required = true)
            @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Người thực hiện; mặc định system")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody List<RefUsageSoDTO> requests
    ) {
        try {
            doInvoiceRefUsageService.recordDoInvoiceUsages(RequestContext.of(cid, uid), requests);
            return ResponseUtils.handlerSuccess();
        } catch (Exception exception) {
            return ResponseUtils.handlerException(exception);
        }
    }

    /** Hoàn trả số lượng tham chiếu DO khi Hóa đơn bị hủy hoặc dòng DO bị xóa */
    @Operation(summary = "Hoàn trả tham chiếu DO → AR-INVOICE",
            description = "Dùng khi hủy Hóa đơn bán hàng hoặc xóa dòng DO khỏi Hóa đơn.")
    @PutMapping("/invoice/release")
    @ActionMapping(action = {Permission.ADMIN, Permission.UPDATE, Permission.CANCEL})
    ResponseEntity<?> releaseDoInvoiceUsages(
            @Parameter(description = "Tenant/company", required = true)
            @RequestHeader(name = "cid") Long cid,
            @Parameter(description = "Người thực hiện; mặc định system")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestBody List<RefUsageSoDTO> requests
    ) {
        try {
            doInvoiceRefUsageService.releaseDoInvoiceUsages(RequestContext.of(cid, uid), requests);
            return ResponseUtils.handlerSuccess();
        } catch (Exception exception) {
            return ResponseUtils.handlerException(exception);
        }
    }

    @PostMapping("/get-data-by-map")
    @ActionMapping(action = Permission.VIEW)
    ResponseEntity<?> getDataByMap(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody RefUsageRequest<BaseTransactionDTO, BaseTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.getDataByMap(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/process-check")
    @ActionMapping(action = {Permission.ADMIN, Permission.VIEW})
    ResponseEntity<?> processCheck(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody RefUsageRequest<BaseTransactionDTO, BaseTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.processCheck(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/process-save")
    @ActionMapping(action = {Permission.ADMIN, Permission.CREATE, Permission.UPDATE})
    ResponseEntity<?> processSave(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody RefUsageRequest<BaseTransactionDTO, BaseTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.processSave(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/process-cancel")
    @ActionMapping(action = {Permission.ADMIN, Permission.UPDATE, Permission.CANCEL})
    ResponseEntity<?> processCancel(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody RefUsageRequest<BaseTransactionDTO, BaseTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(service.processCancel(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/process-save/other")
    @ActionMapping(action = {Permission.ADMIN, Permission.CREATE, Permission.UPDATE})
    ResponseEntity<?> processSaveOther(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody List<RefUsageSoDTO> DTOs
    ) {
        try {
            otherService.processSave(RequestContext.of(cid, uid), DTOs);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/process-cancel/other")
    @ActionMapping(action = {Permission.ADMIN, Permission.CREATE, Permission.UPDATE})
    ResponseEntity<?> processCancelOther(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @RequestBody List<RefUsageSoDTO> DTOs
    ) {
        try {
            otherService.processCancel(RequestContext.of(cid, uid), DTOs);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
