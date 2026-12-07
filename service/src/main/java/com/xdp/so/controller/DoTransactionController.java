package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.response.DoInventoryReferenceResponse;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.dto.search.DoTransactionSearch;
import com.xdp.so.service.DoTransactionService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@Slf4j
@RestController
@RequestMapping("do-transaction")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "DoTransactionController", description = "Do Transaction Controller")
public class DoTransactionController {

    final DoTransactionService doTransactionService;

    @PostMapping("/search")
    @Operation(summary = "Xem chi tiết dòng DO theo điều kiện tìm kiếm",
            description = "Màn Kho có thể truyền doHeaderId để xem dòng của DO đã chọn; kết quả có phân trang "
                    + "page/size trong envelope chuẩn. Xem chi tiết không giữ hàng hoặc ghi usage. "
                    + "Khi kéo làm nguồn GI, dùng list-by/for-inv và kiểm lại quantity/remaining/tồn ở bước lưu/gửi.")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody DoTransactionSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list-by/for-inv")
    @Operation(operationId = "getDoLinesForInventoryReference", summary = "Lấy dòng DO còn lượng để Kho lập GI",
            description = "Chỉ lấy DO đã duyệt, dòng còn hiệu lực trong company và còn lượng theo ref_usage DO–INV-GI. "
                    + "Chọn theo HEADER/TRANSACTION hoặc trộn; dòng trùng được trả một lần. "
                    + "quantity là lượng gốc DO; remainingInfo dùng đơn vị DO, usedQuantity lấy từ usage đã ghi, "
                    + "draftQuantity ở API này bằng 0. GI sẽ kiểm thêm các phiếu nháp/chờ khác và tồn Kho khi lưu/gửi. "
                    + "refId/refCode/refHeaderCode trả về chỉ chính DO để gán vào GI, không phải tham chiếu SO gốc. "
                    + "Giữ locationId của nguồn để phát hiện phạm vi sai; không tự bỏ vị trí hoặc chọn lại bucket. "
                    + "Đây là snapshot đọc, không khóa/giữ tồn hay ghi usage; phải kiểm lại khi phê duyệt GI.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Envelope chứa các dòng DO hợp lệ, có thể là danh sách rỗng",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DoInventoryReferenceResponse.class))),
            @ApiResponse(responseCode = "400", description = "Thiếu request hoặc thiếu ID/type của selector; đọc message",
                    content = @Content(schema = @Schema(implementation = BaseResponse.class)))
    })
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByForInv(
            @Parameter(description = "Company chứa DO, mọi selector được lọc trong company này", example = "137")
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Người thực hiện", example = "inventory-user")
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "siteCode tùy chọn; requests chọn ID header hoặc dòng DO. Không truyền lượng GI "
                            + "để thay lượng gốc tại API đọc nguồn này.",
                    content = @Content(schema = @Schema(implementation = SiteRequest.class), examples = {
                            @ExampleObject(name = "Theo header", value = """
                                    {"requests":[{"type":"HEADER","id":698983341886464}]}
                                    """),
                            @ExampleObject(name = "Theo dòng", value = """
                                    {"requests":[{"type":"TRANSACTION","id":698983343651841}]}
                                    """),
                            @ExampleObject(name = "Trộn và loại trùng", value = """
                                    {"siteCode":"SITE-A","requests":[
                                      {"type":"HEADER","id":698983341886464},
                                      {"type":"TRANSACTION","id":698983343651841}]}
                                    """)
                    }))
            @RequestBody SiteRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getListByForInv(RequestContext.of(cid, uid), request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/process-save/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> processSave(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderId") @PathVariable("doHeaderId") Long doHeaderId,
            @Parameter(description = "Payload Request") @Valid @RequestBody TransactionRequest<DoTransactionDTO> request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.processSave(RequestContext.of(cid, uid), doHeaderId, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    /*@PostMapping("/by-header/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderID") @PathVariable("doHeaderId") Long doHeaderId,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoTransactionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.create(RequestContext.of(cid, uid), doHeaderId, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }*/

    /*@PutMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoTransactionDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }*/

    @DeleteMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.DELETE)
    public ResponseEntity<?> delete(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id
    ) {
        try {
            doTransactionService.delete(RequestContext.of(cid, uid), id);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/get-by-code/{code}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByCode(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable Code") @PathVariable String code
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByCode(RequestContext.of(cid, uid), code));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/get-by-codes")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByCodes(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Codes") @RequestBody Set<String> codes
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByCodes(RequestContext.of(cid, uid), codes));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/get-by-ids")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByIds(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Ids") @RequestBody Set<Long> ids
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByIds(RequestContext.of(cid, uid), ids));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/header/{doHeaderId}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByHeaderId(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderID") @PathVariable("doHeaderId") Long doHeaderId
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByHeaderId(RequestContext.of(cid, uid), doHeaderId));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/header-code/{doHeaderCode}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByHeaderCode(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable DoHeaderCode") @PathVariable("doHeaderCode") String doHeaderCode
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByHeaderCode(RequestContext.of(cid, uid), doHeaderCode));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/get-by/ref-code")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByRefCodes(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @Valid @RequestBody BasicSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(doTransactionService.getByRefCodes(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
