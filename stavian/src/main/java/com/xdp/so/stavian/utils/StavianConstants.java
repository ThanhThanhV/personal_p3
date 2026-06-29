package com.xdp.so.stavian.utils;

/**
 * Hằng số dùng riêng trong module stavian. KHÔNG import com.xdp.so.utils.ApplicationConstants
 * (nằm ở module service) vì lý do tránh circular dependency, xem README.md trong module này.
 */
public final class StavianConstants {

    private StavianConstants() {
    }

    public static final int ENTITY_ACTIVE = 1;
    public static final int ENTITY_INACTIVE = 0;

    /** Đặt validation code theo đúng convention {entity}_{lý do}, ví dụ "sta_so_header_ext_not_found". */
    public static final class ValidationCode {
        private ValidationCode() {
        }

        public static final String sta_so_header_ext_not_found = "sta_so_header_ext_not_found";
        public static final String sta_so_header_ext_already_exists = "sta_so_header_ext_already_exists";
    }
}
