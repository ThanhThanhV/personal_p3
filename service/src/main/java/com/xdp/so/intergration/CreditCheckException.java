package com.xdp.so.intergration;

/**
 * Ném khi CRM/MDM không thể kiểm tra hạn mức (timeout, lỗi kết nối, missing rate).
 * Caller nên map sang HTTP 422 hoặc block SO.
 */
public class CreditCheckException extends RuntimeException {
    public CreditCheckException(String message) {
        super(message);
    }
}
