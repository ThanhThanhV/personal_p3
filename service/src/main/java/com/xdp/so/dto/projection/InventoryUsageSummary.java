package com.xdp.so.dto.projection;

import java.math.BigDecimal;

/** Tổng ref_usage DO → INV-GI đang active; quantity theo đơn vị dòng DO để trừ đúng remainingInfo. */
public record InventoryUsageSummary(Long sourceTransId, BigDecimal quantity) {
}
