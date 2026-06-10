package com.xdp.condition.sdk.utils;

/**
 * Lifecycle status dùng chung cho PriceList & PriceRecord (Phase 2).
 * <p>
 * Luồng chuyển trạng thái:
 * DRAFT -> SUBMITTED -> APPROVED -> ACTIVE -> EXPIRED
 *                    \-> REJECTED
 * (DRAFT/SUBMITTED/APPROVED) -> CANCELLED
 */
public final class PricingLifecycleStatus {

    private PricingLifecycleStatus() {
    }

    /** Đang soạn thảo, chưa gửi duyệt */
    public static final String DRAFT = "DRAFT";
    /** Đã gửi yêu cầu phê duyệt (workflow) */
    public static final String SUBMITTED = "SUBMITTED";
    /** Đã được phê duyệt, chờ kích hoạt */
    public static final String APPROVED = "APPROVED";
    /** Đang được áp dụng (hiệu lực hiện hành) */
    public static final String ACTIVE = "ACTIVE";
    /** Đã hết hiệu lực */
    public static final String EXPIRED = "EXPIRED";
    /** Bị từ chối phê duyệt */
    public static final String REJECTED = "REJECTED";
    /** Đã hủy */
    public static final String CANCELLED = "CANCELLED";
}
