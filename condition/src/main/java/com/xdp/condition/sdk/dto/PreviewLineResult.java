package com.xdp.condition.sdk.dto;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PreviewLineResult {

    Long itemId;

    String itemCode;

    String itemName;

    String method;

    Map<String, Object> resolvedVariables;

    String trace;

    BigDecimal resultPrice;

    String lineStatus;      // SUCCESS | WARN | ERROR

    String errorCode;

    String errorMessage;

    // publishMode warning (Preview only — không ghi DB)
    String warnCode;          // PRICE_EXISTS | PRICE_WILL_EXPIRE | PRICE_WILL_OVERRIDE

    String warnMessage;

    BigDecimal existingPrice; // Giá hiện hành để so sánh trên UI

    @Builder.Default
    boolean savedToItemPrice = false;

    // Effective info (computed per-item via priority chain)
    String matchedScope;   // ITEM | ITEM_GROUP | CATEGORY | BRAND | INHERIT
    String periodCode;     // MONTHLY_2026-06 | QUARTERLY_2026-Q2 | YEARLY_2026 | CUSTOM_... | null=FIXED
    LocalDate effectiveFrom;
    LocalDate effectiveTo;    // null = FIXED (vô hạn)

}
