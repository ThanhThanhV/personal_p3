package com.xdp.so.dto.projection;

import java.math.BigDecimal;
import java.time.Instant;

/** Dòng SO đã duyệt, chưa đóng - đầu vào tính nhu cầu còn phải giao. */
public record SoOpenLine(Long soTransactionId, Long soHeaderId, String soHeaderCode, Long itemId, String itemName,
                         Long siteId, Long warehouseId, String unit, BigDecimal quantity,
                         Instant firstDeliveryDate, Instant lastDeliveryDate, Instant shippingDate, Instant documentDate) {
}
