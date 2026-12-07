package com.xdp.so.migrate.service.refusage;

import java.math.BigDecimal;
import java.util.List;

/** Snapshot Item/quy đổi đọc trực tiếp từ Kho; không phụ thuộc phiên bản SDK mà SO đang publish. */
public record MigrationItem(Long id, String code, String name, String unit, List<Exchange> exchanges) {
    public record Exchange(String fromUnit, String toUnit, BigDecimal rate, boolean wholeQuantityOnly) {
    }
}
