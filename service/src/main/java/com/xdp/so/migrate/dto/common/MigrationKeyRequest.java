package com.xdp.so.migrate.dto.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Phần xác thực dùng lại cho các request migrate, cùng mô hình body/query key của Kho.
 * Chỉ chứa dữ liệu transport; policy kiểm key ở controller trước khi mở transaction nghiệp vụ.
 */
@Data
@NoArgsConstructor
@Schema(description = "Thông tin xác thực dùng chung cho các API migrate của SO")
public abstract class MigrationKeyRequest {

    @Schema(description = "Key bảo trì; ưu tiên body.key, sau đó query key, cuối cùng header migration-key cũ. "
            + "Giá trị đã truyền nhưng sai/rỗng bị từ chối, không thử tiếp nguồn key khác.",
            example = "<migration-key>", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String key;
}
