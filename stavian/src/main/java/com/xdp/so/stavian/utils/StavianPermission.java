package com.xdp.so.stavian.utils;

/**
 * Permission action code dùng cho @ActionMapping trong controller của module stavian.
 * KHÔNG import com.xdp.so.utils.ApplicationPermission (module service) — lý do tương tự
 * StavianConstants. Giá trị string cần đăng ký trong hệ thống permission/Keycloak tương ứng.
 */
public final class StavianPermission {

    private StavianPermission() {
    }

    public static final String CREATE = "STA_SO_HEADER_EXT_CREATE";
    public static final String UPDATE = "STA_SO_HEADER_EXT_UPDATE";
    public static final String VIEW = "STA_SO_HEADER_EXT_VIEW";
}
