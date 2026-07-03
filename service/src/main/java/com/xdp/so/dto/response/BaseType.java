package com.xdp.so.dto.response;

import com.xdp.so.model.SoType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaseType implements Serializable {
    private Long id;
    private String code;
    private String name;
    private String description;
    private Integer status;
    private Map<String, Object> extData;

    public static BaseType of(SoType type) {
        return BaseType.builder()
                .id(type.getId())
                .code(type.getCode())
                .name(type.getName())
                .description(type.getDescription())
                .status(type.getStatus())
                .build();
    }

    public static BaseType of(SoType type, Map<String, Object> extData) {
        BaseType bt = of(type);
        bt.setExtData(extData.isEmpty() ? null : extData);
        return bt;
    }
}
