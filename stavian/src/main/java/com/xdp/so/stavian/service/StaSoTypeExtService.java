package com.xdp.so.stavian.service;

import
        com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.stavian.dto.StaSoTypeExtData;
import com.xdp.so.stavian.model.StaSoTypeExt;
import com.xdp.so.stavian.repository.StaSoTypeExtRepo;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Service @RequiredArgsConstructor
public class StaSoTypeExtService {
    private static final int STATUS_ACTIVE = 1;
    final StaSoTypeExtRepo repo;
    final ObjectMapper objectMapper;

    @Transactional
    public void upsert(RequestContext context, Long soTypeId, Map<String, Object> extData) {
        StaSoTypeExt entity = repo.findBySoTypeId(soTypeId).orElseGet(() -> {
            StaSoTypeExt e = new StaSoTypeExt();
            e.setId(SnowflakeId.getInstance().nextId());
            e.setSoTypeId(soTypeId);
            e.setCompanyId(context.getCompanyId());
            e.setCreateBy(context.getRequester());
            e.setCreateDate(context.getRequestTime());
            e.setStatus(STATUS_ACTIVE);
            return e;
        });
        StaSoTypeExtData data = objectMapper.convertValue(extData, StaSoTypeExtData.class);
        entity.setItemCategoryIds(data.getItemCategoryIds());
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());
        repo.save(entity);
    }

    /**
     * Trả về danh sách itemCategoryIds được phép.
     * Empty list = không giới hạn (validate sẽ skip).
     */
    @Transactional(readOnly = true)
    public List<Long> getAllowedCategories(Long soTypeId) {
        return repo.findBySoTypeId(soTypeId)
                .map(e -> e.getItemCategoryIds() != null ? e.getItemCategoryIds() : List.<Long>of())
                .orElse(List.of());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findExtraFieldsAsMap(Long soTypeId) {
        return repo.findBySoTypeId(soTypeId)
                .map(e -> (Map<String, Object>) objectMapper.convertValue(
                        objectMapper.convertValue(e, StaSoTypeExtData.class), Map.class))
                .orElse(Map.of());
    }
}
