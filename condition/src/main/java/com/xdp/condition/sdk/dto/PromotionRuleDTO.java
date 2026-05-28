package com.xdp.condition.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Deprecated
@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionRuleDTO {

    private Long id;
    private Long companyId;
    private String code;
    private String name;
    private String type;
    private Map<String, Object> configs;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant fromDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant toDate;

    private String description;
    private Integer status;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant createDate;

    private String createBy;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant modifiedDate;

    private String updateBy;
    private int score;
    private List<String> tags;
    private Object promotionScore;

    public PromotionRuleDTO(Long id, String code, String name, String type, Instant fromDate, Instant toDate, String description, Integer status, Instant createDate,
                            String createBy, Instant modifiedDate, String updateBy, String[] tags) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.type = type;
        this.fromDate = fromDate;
        this.toDate = toDate;
        // this.discountType = discountType;
        // this.discountValue = discountValue;
        this.description = description;
        this.status = status;
        this.createDate = createDate;
        this.createBy = createBy;
        this.modifiedDate = modifiedDate;
        this.updateBy = updateBy;
        this.tags = tags != null ? new ArrayList<>(Arrays.asList(tags)) : new ArrayList<>();
    }

}

