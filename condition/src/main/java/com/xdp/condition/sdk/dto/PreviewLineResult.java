package com.xdp.condition.sdk.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@Setter
@Builder
public class PreviewLineResult {
    private String itemId;
    private String itemCode;
    private String itemName;
    private String method;
    private Map<String, Object> resolvedVariables;
    private String trace;
    private BigDecimal resultPrice;
    private String lineStatus;      // SUCCESS | ERROR
    private String errorCode;
    private String errorMessage;
    @Builder.Default
    private boolean savedToItemPrice = false;
}
