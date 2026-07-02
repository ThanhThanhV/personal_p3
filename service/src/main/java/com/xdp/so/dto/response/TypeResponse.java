package com.xdp.so.dto.response;

import com.xdp.so.model.SoType;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TypeResponse {

    Long id;
    String code;
    String name;
    String description;
    Long cancelDay;
    String transType;
    Boolean stockCheckEnabled;
    String stockCheckAction;
    Integer status;
    String createBy;
    String updateBy;
    Instant createDate;
    Instant modifiedDate;

    Map<String, Object> extData;

    public static TypeResponse of(SoType type, Map<String, Object> extData) {
        return TypeResponse.builder()
                .id(type.getId())
                .code(type.getCode())
                .name(type.getName())
                .description(type.getDescription())
                .cancelDay(type.getCancelDay())
                .transType(type.getTransType())
                .stockCheckEnabled(type.getStockCheckEnabled())
                .stockCheckAction(type.getStockCheckAction())
                .status(type.getStatus())
                .createBy(type.getCreateBy())
                .updateBy(type.getUpdateBy())
                .createDate(type.getCreateDate())
                .modifiedDate(type.getModifiedDate())
                .extData(extData)
                .build();
    }
}
