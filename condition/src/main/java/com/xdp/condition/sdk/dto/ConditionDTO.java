package com.xdp.condition.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConditionDTO extends XDPBaseDTO {
    private String code;
    private String name;
    private String conditionType;
    private Long parentId;
    private String path;
    private String description;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant effectiveDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant expiryDate;

    // @Builder.Default
    // private String sourceType = "create";
    private String application;
    private String fieldKey;

    public ConditionDTO(Long id, String code, String name, String conditionType, Long parentId, Instant effectiveDate, Instant expiryDate, String application, Integer status,
                        String createBy, Instant createDate, String updateBy, Instant modifiedDate) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.conditionType = conditionType;
        this.parentId = parentId;
        this.effectiveDate = effectiveDate;
        this.expiryDate = expiryDate;
        this.application = application;
        this.status = status;
        this.createBy = createBy;
        this.createDate = createDate;
        this.updateBy = updateBy;
        this.modifiedDate = modifiedDate;
    }

    public ConditionDTO(Long id, String code, String name, Long parentId, String conditionType, String application, String fieldKey) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.parentId = parentId;
        this.conditionType = conditionType;
        this.application = application;
        this.fieldKey = fieldKey;
    }

}
