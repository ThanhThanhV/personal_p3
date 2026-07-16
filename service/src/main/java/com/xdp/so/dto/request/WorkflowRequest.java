package com.xdp.so.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Yêu cầu xử lý quy trình phê duyệt (Workflow)")
public class WorkflowRequest {

    @Schema(description = "Người yêu cầu")
    String requestedBy;

    @Schema(description = "ID gốc của chứng từ phê duyệt")
    Long rootId;

}
