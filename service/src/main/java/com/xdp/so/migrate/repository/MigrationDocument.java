package com.xdp.so.migrate.repository;

import java.math.BigDecimal;

/** Snapshot JDBC có kiểu; giữ riêng mã header thực và snapshot trên dòng để phát hiện cặp nguồn sai. */
public record MigrationDocument(
        String type, Long id, String code, Long headerId, String headerCode, String storedHeaderCode,
        Integer headerStatus, Integer lineStatus, Long refId, String refCode, String refHeaderCode,
        String itemCode, String itemName, String siteCode, String warehouseCode, Long locationId, boolean posted,
        String unit, BigDecimal quantity
) {
}
