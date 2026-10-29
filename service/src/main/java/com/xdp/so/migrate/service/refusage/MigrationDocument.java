package com.xdp.so.migrate.service.refusage;

import java.math.BigDecimal;

/**
 * Snapshot JDBC có kiểu để planner đối soát mà không gọi lại DB theo dòng.
 * headerCode là mã từ header thật, storedHeaderCode là mã đã lưu trên dòng; giữ cả hai để phát hiện lệch nguồn.
 * posted chỉ xác nhận history xuất của GI; trạng thái approved không tự thay thế bằng chứng đã trừ tồn.
 */
public record MigrationDocument(
        String type, Long id, String code, Long headerId, String headerCode, String storedHeaderCode,
        Integer headerStatus, Integer lineStatus, Long refId, String refCode, String refHeaderCode,
        String itemCode, String itemName, String siteCode, String warehouseCode, Long locationId, boolean posted,
        String unit, BigDecimal quantity
) {
}
