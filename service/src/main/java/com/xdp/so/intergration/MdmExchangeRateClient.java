package com.xdp.so.intergration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Client lấy tỷ giá từ MDM.
 * FR-013 — OD-002: MDM Exchange Rate API chưa confirm.
 * Phase 1: stub — cùng tiền tệ trả 1, khác tiền tệ trả empty (block SO).
 * Phase 2: thay bằng real HTTP call khi OD-002 confirmed.
 */
@Service
@Slf4j
public class MdmExchangeRateClient {

    /**
     * Lấy tỷ giá từ fromCurrency sang toCurrency.
     * Trả Optional.empty() nếu không tìm thấy.
     */
    public Optional<BigDecimal> getExchangeRate(String fromCurrency, String toCurrency) {
        if (fromCurrency != null && fromCurrency.equalsIgnoreCase(toCurrency)) {
            return Optional.of(BigDecimal.ONE);
        }
        // TODO OD-002: thay bằng real MDM Exchange Rate API — cần confirm path + schema với MDM/Finance.
        // TODO OD-004: tỷ giá ngày nào? Ngày tạo SO hay tỷ giá mới nhất MDM? Cần confirm với Finance.
        log.warn("[FR-013] MDM Exchange Rate stub: no rate for {}->{}, returning empty (BLOCK)", fromCurrency, toCurrency);
        return Optional.empty();
    }
}
