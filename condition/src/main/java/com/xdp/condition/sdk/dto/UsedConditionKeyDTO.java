package com.xdp.condition.sdk.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UsedConditionKeyDTO {

    Long refId;
    String refType;

    String sourceApplication;
    String sourceType;
    String sourceCode;
    String fieldKey;

    Long conditionId;
    String valueKey;
    String operator;

}