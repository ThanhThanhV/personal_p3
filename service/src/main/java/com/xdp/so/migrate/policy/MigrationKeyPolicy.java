package com.xdp.so.migrate.policy;

import com.xdp.so.migrate.constant.MigrationConstants.Validation;
import com.xdp.so.migrate.dto.common.MigrationKeyRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Điểm kiểm key chung để thêm nghiệp vụ migrate không phải sao chép logic vào từng controller.
 * Giữ cấu hình key hiện có của ref_usage làm fallback; migration.key là cấu hình dùng chung về sau.
 * Không sao chép key cứng từ Kho: SO vẫn mặc định khóa nếu chưa cấu hình, và vẫn kiểm quyền ADMIN ở API.
 */
@Component
public class MigrationKeyPolicy {

    private final String configuredKey;

    public MigrationKeyPolicy(@Value("${migration.key:${migration.ref-usage.key:"
            + "${SCM_SO_MIGRATION_KEY:${SCM_SO_REF_USAGE_MIGRATION_KEY:}}}}") String configuredKey) {
        this.configuredKey = configuredKey;
    }

    /** Body/query giống Kho; header cũ chỉ dùng khi hai nguồn trước không được truyền. */
    public void validate(MigrationKeyRequest request, String queryKey, String legacyHeaderKey) {
        String supplied = request != null && request.getKey() != null ? request.getKey()
                : queryKey != null ? queryKey : legacyHeaderKey;
        if (configuredKey == null || configuredKey.isBlank() || supplied == null
                || !MessageDigest.isEqual(configuredKey.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            throw Validation.KEY_INVALID.exception();
        }
    }
}
