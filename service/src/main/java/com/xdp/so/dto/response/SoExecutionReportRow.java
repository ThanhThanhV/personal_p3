package com.xdp.so.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 1 dòng Báo cáo thực hiện đơn bán hàng = 1 dòng hàng của SO (so_transaction).
 * 1 SO tách nhiều DO → vẫn 1 dòng, các DO nằm trong {@link #doRefs}.
 * Tên (khách hàng, kho, loại đơn, mã hàng) do FE resolve từ catalog theo mã/id.
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Dòng Báo cáo thực hiện đơn bán hàng")
public class SoExecutionReportRow {

    @Schema(description = "ID đơn bán hàng")
    Long soId;

    @Schema(description = "Mã đơn bán hàng")
    String soCode;

    @Schema(description = "Ngày đặt hàng (Ngày chứng từ SO)")
    Instant orderDate;

    @Schema(description = "Loại đơn bán hàng (mã)")
    String type;

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "Loại tiền")
    String currency;

    @Schema(description = "Tỷ giá")
    BigDecimal exchangeRate;

    @Schema(description = "Trạng thái SO")
    Integer status;

    @Schema(description = "ID dòng hàng SO")
    Long soTransactionId;

    @Schema(description = "ID hàng hoá vật tư")
    Long itemId;

    @Schema(description = "Tên hàng hoá vật tư")
    String itemName;

    @Schema(description = "ID kho")
    Long warehouseId;

    @Schema(description = "Đơn vị tính (mã)")
    String unit;

    @Schema(description = "Số lượng bán")
    BigDecimal quantity;

    @Schema(description = "Số lượng xuất kho: tổng SL các DO đã duyệt (đã xuất khỏi kho) tham chiếu dòng SO")
    BigDecimal issuedQuantity;

    @Schema(description = "Số lượng còn phải xuất = Số lượng bán − Số lượng xuất kho")
    BigDecimal remainingQuantity;

    @Schema(description = "Tiến độ: NOT_ISSUED / PARTIAL / COMPLETED")
    String progress;

    @Schema(description = "DO tham chiếu (không gồm DO đã từ chối / huỷ)")
    List<DoRef> doRefs = new ArrayList<>();

    /** Constructor cho JPQL {@code SELECT NEW}. */
    public SoExecutionReportRow(Long soId, String soCode, Instant orderDate, String type, String customerCode,
                                String currency, BigDecimal exchangeRate, Integer status,
                                Long soTransactionId, Long itemId, String itemName, Long warehouseId, String unit,
                                BigDecimal quantity, BigDecimal issuedQuantity) {
        this.soId = soId;
        this.soCode = soCode;
        this.orderDate = orderDate;
        this.type = type;
        this.customerCode = customerCode;
        this.currency = currency;
        this.exchangeRate = exchangeRate;
        this.status = status;
        this.soTransactionId = soTransactionId;
        this.itemId = itemId;
        this.itemName = itemName;
        this.warehouseId = warehouseId;
        this.unit = unit;
        this.quantity = quantity != null ? quantity : BigDecimal.ZERO;
        this.issuedQuantity = issuedQuantity != null ? issuedQuantity : BigDecimal.ZERO;
        this.remainingQuantity = this.quantity.subtract(this.issuedQuantity);
        this.doRefs = new ArrayList<>();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    @Schema(description = "DO tham chiếu")
    public static class DoRef {
        @Schema(description = "ID lệnh xuất hàng")
        Long id;
        @Schema(description = "Mã lệnh xuất hàng")
        String code;
    }
}
