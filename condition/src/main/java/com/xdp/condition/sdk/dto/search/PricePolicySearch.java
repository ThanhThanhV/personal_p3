package com.xdp.condition.sdk.dto.search;

import lombok.Data;

/**
 * Tham số tìm kiếm phân trang cho danh sách Chính sách giá.
 * Gửi qua POST body tới endpoint /price-policy/list.
 */
@Data
public class PricePolicySearch {

    /**
     * Từ khoá tìm kiếm — so khớp mờ (ILIKE) trên cả code và name.
     * Null hoặc rỗng = không lọc theo từ khoá.
     */
    private String keyword;

    /**
     * Lọc theo status (trường soft-delete từ PersistableEntity).
     * 1 = đang hoạt động (mặc định), 0 = đã xoá mềm, -1 = tất cả.
     */
    private Integer status = 1;

    /**
     * Lọc theo trạng thái workflow.
     * Giá trị: DRAFT | PENDING_APPROVE | APPROVED | REJECTED.
     * Null = không lọc theo state.
     */
    private String state;

    /** Số trang (0-based). Mặc định: 0. */
    private int page = 0;

    /** Kích thước trang. Mặc định: 20. */
    private int size = 20;
}
