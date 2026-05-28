package com.xdp.condition.sdk.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Base payload apply item")
public class BaseRuleApplyItemsRequest {

    @Schema(
            description = "Ngày hiệu lực",
            example = "2026-06-01T00:00:00+07:00"
    )
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant documentDate;

    @ArraySchema(
            schema = @Schema(
                    description = "Danh sách rule id",
                    example = "1001"
            )
    )
    List<Long> ruleIds;

    @ArraySchema(
            schema = @Schema(
                    implementation = RuleApplyItemRequest.class
            )
    )
    List<RuleApplyItemRequest> items;
}