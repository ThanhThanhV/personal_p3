package com.xdp.so.provider;

import com.xdp.lib.dto.RequestContext;

import java.util.Map;

public interface ISoTypeExtension {
    String getModuleCode();
    /** Gọi sau khi SoType Core đã lưu — ghi dữ liệu mở rộng */
    void afterSave(RequestContext context, Long soTypeId, Map<String, Object> extData);

    /** Đọc extData để trả về cùng response SoType */
    Map<String, Object> loadExtraFields(RequestContext context, Long soTypeId);

    /**
     * Validate item category khi tạo dòng SO.
     * itemCategoryId = null → skip validate (item không có category).
     * Throw BusinessException nếu không hợp lệ.
     */
    void validateItemCategory(RequestContext context, Long soTypeId, Long itemCategoryId);
}
