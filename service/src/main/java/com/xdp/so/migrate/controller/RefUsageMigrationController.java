package com.xdp.so.migrate.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.policy.utils.Permission;
import com.xdp.so.migrate.dto.request.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResponse;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResult;
import com.xdp.so.migrate.service.MigrationMessages;
import com.xdp.so.migrate.service.RefUsageMigrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Slf4j
@RestController
@RequestMapping("/migrate-data/ref-usage")
@Tag(name = "SO–DO–GI Ref Usage Migration", description = "Đối soát và dựng lại usage từ chứng từ, chỉ ghi schema SO")
public class RefUsageMigrationController {
    private final RefUsageMigrationService service;
    private final MigrationMessages messages;
    private final String configuredKey;

    public RefUsageMigrationController(RefUsageMigrationService service, MigrationMessages messages,
                                      @Value("${migration.ref-usage.key:${SCM_SO_REF_USAGE_MIGRATION_KEY:}}")
                                      String key) {
        this.service = service;
        this.messages = messages;
        configuredKey = key;
    }

    @PostMapping("/sync")
    @ActionMapping(action = Permission.ADMIN)
    @Operation(operationId = "syncSalesDeliveryIssueRefUsage", summary = "Kiểm tra/đồng bộ lại ref_usage SO–DO–GI",
            description = "Phạm vi toàn company trong cid, tối đa maxRows dòng SO/DO/GI. checkOnly bắt buộc: "
                    + "true chỉ đọc; false khóa bảo trì NOWAIT, kiểm lại rồi xóa/thay duy nhất SO→DO và DO→INV-GI "
                    + "trong một transaction. BLOCKED không ghi gì. DO pending/approved dùng lượng SO đã duyệt; "
                    + "GI-SO đã ghi sổ, chưa hủy/đảo dùng lượng DO đã duyệt; loại GI release cho Picking. "
                    + "Đọc Item/quy đổi trực tiếp từ schema Kho đã cấu hình, không gọi API từng dòng. "
                    + "Quantity theo đơn vị nguồn, baseQuantity theo Item Kho; chặn thiếu quy đổi, mất chính xác "
                    + "và tổng vượt nguồn. Không sửa allocation/tồn/chứng từ hoặc usage loại khác. "
                    + "Chỉ chạy khi writer nghiệp vụ tạm dừng; nếu đang bận thì trả lỗi để chạy lại. "
                    + "Cần quyền ADMIN và header migration-key khớp SCM_SO_REF_USAGE_MIGRATION_KEY; chưa cấu hình "
                    + "key thì API bị khóa. Có thể chạy lại: dữ liệu được tính từ nguồn, không cộng delta cũ.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Envelope success=true: đọc data.state và errorCount. "
                    + "CHECKED hợp lệ chưa ghi; BLOCKED có lỗi; SYNCED đã thay usage toàn phạm vi",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = RefUsageMigrationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Request/key sai, quá giới hạn hoặc writer đang bận; "
                    + "không thay dữ liệu. Lỗi từng chứng từ được trả trong data.errors ở HTTP 200/BLOCKED",
                    content = @Content(schema = @Schema(implementation = BaseResponse.class))),
            @ApiResponse(responseCode = "403", description = "Thiếu quyền ADMIN", content = @Content)
    })
    public ResponseEntity<?> sync(
            @Parameter(description = "Company cần đồng bộ; dữ liệu company khác không bị thay đổi", required = true,
                    example = "137") @RequestHeader("cid") Long cid,
            @Parameter(description = "Người vận hành để ghi audit", example = "migration-operator")
            @RequestHeader(value = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Khóa bảo trì từ cấu hình server, không dùng service key thông thường",
                    required = true, schema = @Schema(type = "string", format = "password"))
            @RequestHeader("migration-key") String key,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    description = "Chạy kiểm tra trước, kiểm tra data.errors; sync luôn tính/kiểm lại dưới khóa",
                    content = @Content(schema = @Schema(implementation = RefUsageMigrationRequest.class),
                            examples = {
                                    @ExampleObject(name = "Kiểm tra", value = """
                                            {"checkOnly":true,"maxRows":50000,"detailLimit":200}
                                            """),
                                    @ExampleObject(name = "Đồng bộ", value = """
                                            {"checkOnly":false,"maxRows":50000,"detailLimit":200}
                                            """)
                            }))
            @RequestBody RefUsageMigrationRequest request) {
        try {
            if (configuredKey == null || configuredKey.isBlank() || key == null
                    || !MessageDigest.isEqual(configuredKey.getBytes(StandardCharsets.UTF_8),
                    key.getBytes(StandardCharsets.UTF_8))) {
                throw new BusinessException("9514", messages.text("key.invalid"));
            }
            RefUsageMigrationResult result = service.run(RequestContext.of(cid, uid), request);
            return ResponseUtils.handlerSuccess(result);
        } catch (CannotAcquireLockException exception) {
            return ResponseUtils.handlerException(new BusinessException("9512", messages.text("sync.busy")));
        } catch (DataAccessException exception) {
            log.error("Ref usage migration failed for company {}", cid, exception);
            return ResponseUtils.handlerException(new BusinessException("9513", messages.text("storage.unavailable")));
        } catch (BusinessException exception) {
            return ResponseUtils.handlerException(exception);
        }
    }
}
