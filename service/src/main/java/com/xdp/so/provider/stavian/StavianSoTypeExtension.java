package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.provider.ISoTypeExtension;
import com.xdp.so.stavian.service.StaSoTypeExtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service@RequiredArgsConstructor
public class StavianSoTypeExtension implements ISoTypeExtension {
    final StaSoTypeExtService staSoTypeExtService;

    @Override public String getModuleCode() { return "STAVIAN"; }

    @Override
    public void afterSave(RequestContext ctx, String soTypeCode, Map<String, Object> extData) {
        staSoTypeExtService.upsert(ctx, soTypeCode, extData);
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext ctx, String soTypeCode) {
        return staSoTypeExtService.findExtraFieldsAsMap(soTypeCode, ctx.getCompanyId());
    }

    @Override
    public void validateItemCategory(RequestContext ctx, String soTypeCode, Collection<Long> itemCategoryIds) {
        List<Long> allowed = staSoTypeExtService.getAllowedCategories(soTypeCode, ctx.getCompanyId());
        if (allowed.isEmpty()) return;           // không cấu hình = không giới hạn
        List<Long> itemIds = itemCategoryIds == null ? List.of() :
                itemCategoryIds.stream().filter(Objects::nonNull).toList();
        if (itemIds.isEmpty()) return;           // item không có category nào = không validate
        boolean matched = itemIds.stream().anyMatch(allowed::contains);
        if (!matched) {
            throw new BusinessException(
                    "Item category không được phép trong loại đơn hàng này. Danh mục hợp lệ: " + allowed
            );
        }
    }
}
