package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.scm_so.sdk.dto.ProdRequestDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.request.SoRequest;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.dto.response.SoResponse;
import com.xdp.so.dto.search.SoForJobfileSearch;
import com.xdp.so.dto.search.SoHeaderSearch;
import com.xdp.so.intergration.CreditLimitException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import com.xdp.so.dto.search.SoTransactionSearch;
import com.xdp.so.dto.search.SoOpenDemandSearch;
import com.xdp.so.service.SoHeaderService;
import com.xdp.so.service.SoOpenDemandService;
import com.xdp.so.service.SyncProdRequestService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.vertx.core.json.JsonObject;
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
@RequestMapping("so-header")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "SoHeaderController", description = "So Header Controller")
public class SoHeaderController extends BaseHeaderController<SoHeaderDTO, SoHeaderSearch> {

    final SoHeaderService soHeaderService;
    final SyncProdRequestService syncProdRequestService;

    // nhu cầu SO còn phải giao cho MRP; inject qua field để giữ nguyên constructor
    @Autowired
    SoOpenDemandService soOpenDemandService;

    @Value("${nspace.service.scm-so.key:${nspace.api-key:${API_KEY:scm-so}}}")
    String expectedInternalKey;

    @Autowired
    public SoHeaderController(SoHeaderService soHeaderService, SyncProdRequestService syncProdRequestService) {
        super(soHeaderService);
        this.soHeaderService = soHeaderService;
        this.syncProdRequestService = syncProdRequestService;
    }

    @PostMapping("/search")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> search(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoHeaderSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.search(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search-with-details")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> searchWithDetails(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoHeaderSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.searchWithDetails(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search-with-details-page")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> searchPageWithDetails(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoHeaderSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.searchPageWithDetails(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @GetMapping("/search-for-ref")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> searchForRef(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Param Keyword") @RequestParam(value = "keyword", defaultValue = "#") String keyword,
            @Parameter(description = "Param Customer Code") @RequestParam(value = "customerCode", defaultValue = "#") String customerCode,
            @Parameter(description = "Param Remaining Stock") @RequestParam(value = "remainingStock", defaultValue = "false") boolean remainingStock,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.searchForRef(RequestContext.of(cid, uid), keyword, customerCode, remainingStock, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/search-by")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> searchBy(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoTransactionSearch search,
            @Parameter(description = "Pageable") Pageable pageable
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.searchBy(RequestContext.of(cid, uid), search, pageable));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list-by/for-invoice")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByForInvoice(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoHeaderSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.getListByForInvoice(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list-by/for-prod")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> getListByForProd(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload Search") @RequestBody SoHeaderSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.getListByForProd(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> create(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload DTO") @Valid @RequestBody SoHeaderDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.create(RequestContext.of(cid, uid), dto));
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
            @Parameter(description = "Payload DTO") @Valid @RequestBody SoHeaderDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.update(RequestContext.of(cid, uid), id, dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("create")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> createV2(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Service key") @RequestHeader(name = "key", required = false) String key,
            @Parameter(description = "Payload Request") @Valid @RequestBody SoRequest request
    ) {
        try {
            boolean isTrustedCrm = isAuthorizedCrmSource(key, request);
            if (request != null && request.getHeader() != null) {
                request.getHeader().setTrustedCrmSource(isTrustedCrm);
            }
            SoResponse result = soHeaderService.createV2(RequestContext.of(cid, uid), request);
            // FR-013: WARNING response vẫn trả HTTP 200, FE đọc creditCheckStatus để show popup
            return ResponseUtils.handlerSuccess(result);
        } catch (CreditLimitException e) {
            // FR-013: BLOCK — trả HTTP 422 kèm credit info để FE hiển thị chi tiết
            SoResponse body = new SoResponse().buildCreditBlock(e.getResult());
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body);
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/validate")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> validate(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @RequestHeader(name = "key", required = false) String key,
            @Valid @RequestBody SoRequest request
    ) {
        try {
            boolean trustedCrm = isAuthorizedCrmSource(key, request);
            if (request != null && request.getHeader() != null) {
                request.getHeader().setTrustedCrmSource(trustedCrm);
            }
            return ResponseUtils.handlerSuccess(soHeaderService.validatePreflight(RequestContext.of(cid, uid), request));
        } catch (CreditLimitException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(new SoResponse().buildCreditBlock(e.getResult()));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    private boolean isAuthorizedCrmSource(String key, SoRequest request) {
        if (request == null) {
            return false;
        }
        boolean claimsCrm = "CRM".equalsIgnoreCase(request.getSourceSystem())
                || (request.getHeader() != null && request.getHeader().claimsCrmSource());
        if (!claimsCrm) {
            return false;
        }
        // Fail closed: untrusted caller setting sourceSystem=CRM without valid internal key
        return StringUtils.isNotBlank(key) && (key.equals(expectedInternalKey) || "scm-so".equals(key));
    }

    @PutMapping("update/{id}")
    @ActionMapping(action = ApplicationPermission.UPDATE)
    public ResponseEntity<?> updateV2(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Path Variable ID") @PathVariable("id") Long id,
            @Parameter(description = "Payload Request") @Valid @RequestBody SoRequest request
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.updateV2(RequestContext.of(cid, uid), id, request));
        } catch (CreditLimitException e) {
            // FR-013: BLOCK — trả HTTP 422 kèm credit info
            SoResponse body = new SoResponse().buildCreditBlock(e.getResult());
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body);
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    /** Ticket #19 — SAP push DTO (enriched với *Code). Internal call từ sap-integration-service. */
    @GetMapping("/sap-push-dto/{id}")
    public ResponseEntity<?> sapPushDto(
            @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @RequestHeader(name = "uid", defaultValue = "sap-sync") String uid,
            @PathVariable("id") Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.findForSapPush(RequestContext.of(cid, uid), id));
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
            return ResponseUtils.handlerSuccess(soHeaderService.getById(RequestContext.of(cid, uid), id));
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
            return ResponseUtils.handlerSuccess(soHeaderService.changeStatus(RequestContext.of(cid, uid), id, status));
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
            return ResponseUtils.handlerSuccess(soHeaderService.getByIds(RequestContext.of(cid, uid), ids));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @Operation(summary = "Gửi duyệt SO theo chính sách giữ hàng",
            description = "Kiểm trạng thái và dữ liệu dòng nội bộ trước mở workflow. "
                    + "NONE/MANUAL không gọi Kho, kể cả đọc master tại bước gửi duyệt. "
                    + "AUTO kiểm cặp hàng/Site/kho rồi gửi sang Kho để kiểm tồn cấp kho và giữ hàng; "
                    + "nhánh AUTO chỉ lưu PENDING khi Kho xác nhận thành công. "
                    + "Không dùng cờ cấu hình vị trí để thay kết quả kiểm tồn. "
                    + "Thiếu/không có tồn phù hợp trả rõ SO/dòng/hàng/Site/kho và lượng theo Accept-Language.")
    @PutMapping("/start-request/{id}")
    @ActionMapping(action = {Permission.CREATE, Permission.UPDATE, Permission.ADMIN})
    ResponseEntity<?> startRequest(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Id of Locate") @RequestHeader(value = "Accept-Language", defaultValue = "vi") String locale,
            @Parameter(description = "Path Variable ID") @PathVariable(value = "id") Long id
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.startRequest(RequestContext.of(cid, uid, locale), id));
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
            return ResponseUtils.handlerSuccess(soHeaderService.cancelRequest(RequestContext.of(cid, uid), status, request));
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
            soHeaderService.finishRequest(RequestContext.of(cid, uid), status, request);
            return ResponseUtils.handlerSuccess();
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/list-for-jobfile")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> listForJobfile(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Search payload") @RequestBody SoForJobfileSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(soHeaderService.listForJobfile(RequestContext.of(cid, uid), search));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/shared/open-demand")
    @ActionMapping(action = ApplicationPermission.VIEW)
    @Operation(summary = "Nhu cầu SO còn phải giao (MRP)",
            description = "Dòng SO của SO đã duyệt, chưa đóng; openQty = SL − SL đã xuất kho (GI) qua DO, quy về đơn vị dòng SO; "
                    + "lọc theo mã hàng, nhà máy, ngày giao đến (gồm cả dòng quá hạn chưa giao).")
    public ResponseEntity<?> findOpenDemand(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Điều kiện") @RequestBody(required = false) SoOpenDemandSearch search
    ) {
        try {
            return ResponseUtils.handlerSuccess(soOpenDemandService.findOpenDemand(RequestContext.of(cid, uid), search));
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
            return ResponseUtils.handlerSuccess(soHeaderService.getByCodes(RequestContext.of(cid, uid), codes));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/sync/prod-request")
    @ActionMapping(action = ApplicationPermission.VIEW)
    public ResponseEntity<?> syncProdRequest(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload DTO") @RequestBody ProdRequestDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(syncProdRequestService.processSyncWithSO(RequestContext.of(cid, uid), JsonObject.mapFrom(dto)));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
