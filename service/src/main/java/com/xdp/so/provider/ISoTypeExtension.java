package com.xdp.so.provider;

import com.xdp.lib.dto.RequestContext;

import java.util.Collection;
import java.util.Map;

public interface ISoTypeExtension {
    String getModuleCode();
    /** Gọi sau khi SoType Core đã lưu — ghi dữ liệu mở rộng */
    void afterSave(RequestContext context, String code, Map<String, Object> extData);

    /** Đọc extData để trả về cùng response SoType */
    Map<String, Object> loadExtraFields(RequestContext context, String code);

    /**
     * Validate item category khi tạo dòng SO.
     * itemCategoryIds = các category id của item (goodsTypeId, goodsOriginId, goodsGroupId, goodsPropertyId —
     * đều tham chiếu cùng bảng category bên scm-inv-service, khác nhau ở "type").
     * Pass nếu BẤT KỲ id nào nằm trong danh sách cho phép (OR). Id null bị bỏ qua.
     * Throw BusinessException nếu không hợp lệ.
     */
    void validateItemCategory(RequestContext context, String code, Collection<Long> itemCategoryIds);
}
