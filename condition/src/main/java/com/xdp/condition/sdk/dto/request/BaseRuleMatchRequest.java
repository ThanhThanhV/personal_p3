package com.xdp.condition.sdk.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Base payload match rule theo field động")
public class BaseRuleMatchRequest {

    @Schema(
            description = "Ngày hiệu lực. Null sẽ lấy thời gian hiện tại",
            example = "2026-06-01T00:00:00+07:00"
    )
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssXXX",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Instant documentDate;

    @Schema(
            description = "Field động dùng để match rule",
            example = """
                    {
                      "customerGroup":"VIP",
                      "provinceCode":"HN",
                      "saleOrg":"NORTH"
                    }
                    """
    )
    Map<String, Object> fields;

}