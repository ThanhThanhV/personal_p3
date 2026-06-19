package com.xdp.condition.sdk.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    private String lineStatus;      // SUCCESS | WARN | ERROR
    private String errorCode;
    private String errorMessage;
    // publishMode warning (Preview only — không ghi DB)
    private String warnCode;          // PRICE_EXISTS | PRICE_WILL_EXPIRE | PRICE_WILL_OVERRIDE
    private String warnMessage;
    private BigDecimal existingPrice; // Giá hiện hành để so sánh trên UI
    @Builder.Default
    private boolean savedToItemPrice = false;

    // Effective info (computed per-item via priority chain)
    private String    matchedScope;   // ITEM | ITEM_GROUP | CATEGORY | BRAND | INHERIT
    private String    periodCode;     // MONTHLY_2026-06 | QUARTERLY_2026-Q2 | YEARLY_2026 | CUSTOM_... | null=FIXED
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;    // null = FIXED (vô hạn)
}
