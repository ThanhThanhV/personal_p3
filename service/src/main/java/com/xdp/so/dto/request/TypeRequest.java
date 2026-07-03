package com.xdp.so.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.so.utils.ApplicationConstants;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TypeRequest {
    private Long id;
    private String name;
    private String code;
    //thời gian chờ
    private Long cancelDay;
    private Map<String, Object> locale;
    private String description;
    //loại giao dịch lấy từ MD
    private String transType;

    @Builder.Default
    private Boolean stockCheckEnabled = false;

    @Builder.Default
    private String stockCheckAction = ApplicationConstants.StockCheckAction.WARNING.name();

    @Builder.Default
    private Integer status = ApplicationConstants.ENTITY_ACTIVE;

    Map<String, Object> extData;

    public Map<String, Object> getExtData() {
        if (extData == null) {
            extData = new HashMap<>();
        }
        return extData;
    }
}
