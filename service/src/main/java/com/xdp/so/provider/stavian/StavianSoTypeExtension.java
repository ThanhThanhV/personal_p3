package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.provider.ISoTypeExtension;
import com.xdp.so.stavian.service.StaSoTypeExtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service@RequiredArgsConstructor
public class StavianSoTypeExtension implements ISoTypeExtension {
    final StaSoTypeExtService staSoTypeExtService;

    @Override public String getModuleCode() { return "STAVIAN"; }

    @Override
    public void afterSave(RequestContext ctx, Long soTypeId, Map<String, Object> extData) {
        staSoTypeExtService.upsert(ctx, soTypeId, extData);
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext ctx, Long soTypeId) {
        return staSoTypeExtService.findExtraFieldsAsMap(soTypeId);
    }

    @Override
    public void validateItemCategory(RequestContext ctx, Long soTypeId, Long itemCategoryId) {
        List<Long> allowed = staSoTypeExtService.getAllowedCategories(soTypeId);
        if (allowed.isEmpty()) return;           // không cấu hình = không giới hạn
        if (itemCategoryId == null) return;      // item không có category = không validate
        if (!allowed.contains(itemCategoryId)) {
            throw new BusinessException(
                    "Item category không được phép trong loại đơn hàng này. Danh mục hợp lệ: " + allowed
            );
        }
    }
}
