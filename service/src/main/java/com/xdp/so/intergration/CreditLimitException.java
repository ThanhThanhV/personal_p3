package com.xdp.so.intergration;

import com.xdp.so.dto.response.CreditCheckResult;
import lombok.Getter;

/**
 * Ném khi SO bị BLOCK bởi credit limit check (FR-013).
 * Caller (controller) map sang HTTP 422 với body chứa credit info.
 */
@Getter
public class CreditLimitException extends RuntimeException {
    private final CreditCheckResult result;

    public CreditLimitException(CreditCheckResult result) {
        super(result.getBlockReason() != null ? result.getBlockReason() : "Đơn hàng vượt quá hạn mức tín dụng của KH");
        this.result = result;
    }
}
