package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.request.DoRequest;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.dto.search.DoHeaderSearch;
import com.xdp.so.service.DoDeliveryInfoService;
import com.xdp.so.service.DoHeaderService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@Slf4j
@RestController
@RequestMapping("do-header")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "DoHeaderController", description = "Do Header Controller")
public class DoHeaderController extends BaseHeaderController<DoHeaderDTO, DoHeaderSearch> {

    final DoHeaderService doHeaderService;
    final DoDeliveryInfoService doDeliveryInfoService;

    @Autowired
    public DoHeaderController(DoHeaderService doHeaderService, DoDeliveryInfoService doDeliveryInfoService) {
        super(doHeaderService);
        this.doHeaderService = doHeaderService;
        this.doDeliveryInfoService = doDeliveryInfoService;
    }

    /** Tab Thông tin giao hàng: xem trước dữ liệu thừa hưởng (đã gom nhóm) từ danh sách mã SO. Không ghi DB. */
    @PostMapping("/delivery-info/inherit")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> inheritDeliveryInfo(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Danh sách mã SO") @RequestBody Set<String> soCodes
    ) {
        try {
            return ResponseUtils.handlerSuccess(doDeliveryInfoService.inheritFromSo(RequestContext.of(cid, uid), soCodes));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody DoHeaderSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/search-for-ref")
    @Operation(summary = "Tìm header DO để lập chứng từ tham chiếu",
            description = "Dùng cho bước chọn DO trước khi Kho gọi list-by/for-inv lấy dòng. "
                    + "Phân trang theo page/size trong envelope chuẩn. remainingStock=true lọc lượng DO còn "
                    + "chưa dùng theo ref_usage DO–INV-GI; tên tham số này không có nghĩa là kiểm tồn vật lý Kho. "
                    + "Kết quả là snapshot chỉ đọc, không giữ hàng và không bảo đảm lần kéo sau vẫn còn lượng.")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> searchForRef(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Từ khóa tìm DO; # là không lọc từ khóa", example = "#")
            @RequestParam(value = "keyword", defaultValue = "#") String keyword,
            @Parameter(description = "true chỉ lấy DO còn lượng tham chiếu, không phải tồn khả dụng Inventory",
                    example = "true")
            @RequestParam(value = "remainingStock", defaultValue = "false") boolean remainingStock,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.searchForRef(RequestContext.of(cid, uid), keyword, remainingStock, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    /*@PostMapping("/list/has-so")
    @ActionMapping(action = ApplicationPermission.VIEW)
    protected ResponseEntity<?> getListBy(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody DoHeaderSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.getListHasSO(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }*/

    @PostMapping("/list-by/for-invoice")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByForInvoice(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody DoHeaderSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.getListByForInvoice(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoHeaderDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.create(RequestContext.of(cid, uid), dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> update(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoHeaderDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("create")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> createV2(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Request") @Valid @RequestBody DoRequest requestt
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.createV2(RequestContext.of(cid, uid), requestt));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("update/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> updateV2(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Payload Request") @Valid @RequestBody DoRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.updateV2(RequestContext.of(cid, uid), id, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/{id}")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> findById(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.getById(RequestContext.of(cid, uid), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/change-status/{id}/{status}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> changeStatus(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Path Variable Status") @PathVariable("status") Integer status
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.changeStatus(RequestContext.of(cid, uid), id, status));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/get-by-ids")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getByIds(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload IDs") @RequestBody Set<Long> ids
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.getByIds(RequestContext.of(cid, uid), ids));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/start-request/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE, Permission.ADMIN})
    ResponseEntity<?> startRequest(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Id of Locate") @RequestHeader(value = "Accept-Language", defaultValue = "vi") String locale,
            @Parameter(description = "Path Variable ID") @PathVariable(value = "id") Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.startRequest(RequestContext.of(cid, uid, locale), id));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PutMapping("/cancel-request")
    @ActionMapping(action = {Permission.CANCEL, Permission.ADMIN})
    ResponseEntity<?> cancelRequest(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Param Status") @RequestParam(value = "status", required = false) Integer status,
            @Parameter(description = "Payload Request") @RequestBody WorkflowRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.cancelRequest(RequestContext.of(cid, uid), status, request));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/finish-request")
    @ActionMapping(action = {Permission.UPDATE, Permission.ADMIN})
    ResponseEntity<?> finishRequest(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Param Status") @RequestParam(value = "status") Integer status,
            @Parameter(description = "Payload Request") @RequestBody WorkflowRequest request
    ) {
        try {
            doHeaderService.finishRequest(RequestContext.of(cid, uid), status, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/sync-inventory")
    @ActionMapping(action = Permission.VIEW)
    ResponseEntity<?> syncInventory(
            @Parameter(description = "Id of Company") @RequestHeader Long cid,
            @Parameter(description = "Id of User") @RequestHeader String uid,
            @Parameter(description = "Param Sync Auto") @RequestParam(value = "syncAuto", defaultValue = "false") boolean syncAuto,
            @Parameter(description = "Payload Request") @RequestBody WorkflowRequest request
    ) {
        try {
            Long rootId = request.getRootId();
            doHeaderService.syncInventory(RequestContext.of(cid, uid), rootId, syncAuto);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
