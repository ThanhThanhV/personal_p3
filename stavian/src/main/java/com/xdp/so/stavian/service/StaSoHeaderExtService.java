package com.xdp.so.stavian.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.stavian.dto.StaSoHeaderExtData;
import com.xdp.so.stavian.model.StaSoHeaderExt;
import com.xdp.so.stavian.repository.StaSoHeaderExtRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class StaSoHeaderExtService {

    /** status active cho side-car (stavian không depend service nên không dùng ApplicationConstants). */
    private static final int STATUS_ACTIVE = 1;

    final StaSoHeaderExtRepo repo;
    final ObjectMapper objectMapper;

    @Transactional
    public void upsert(RequestContext context, Long soHeaderId, Map<String, Object> extData) {
        StaSoHeaderExt entity = repo.findBySoHeaderId(soHeaderId).orElseGet(() -> {
            StaSoHeaderExt e = new StaSoHeaderExt();
            e.setId(SnowflakeId.getInstance().nextId());
            e.setSoHeaderId(soHeaderId);
            e.setCompanyId(context.getCompanyId());
            e.setCreateBy(context.getRequester());
            e.setCreateDate(context.getRequestTime());
            e.setStatus(STATUS_ACTIVE);
            return e;
        });
        // Map -> DTO -> entity (chỉ update business fields, giữ nguyên id/soHeaderId/companyId/audit)
        try {
            StaSoHeaderExtData data = objectMapper.convertValue(extData, StaSoHeaderExtData.class);
            objectMapper.updateValue(entity, data);
        } catch (Exception e) {
            throw new BusinessException("Failed to map extData to StaSoHeaderExt: " + e.getMessage());
        }
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());
        repo.save(entity);
    }

    public boolean isTermBelongToVersion(String termId, String versionId) {
        return true;
    }

    @Transactional
    public void cancel(RequestContext context, Long soHeaderId, Integer status) {
        repo.findBySoHeaderId(soHeaderId).ifPresent(entity -> {
            entity.setStatus(status);
            entity.setUpdateBy(context.getRequester());
            entity.setModifiedDate(context.getRequestTime());
            repo.save(entity);
        });
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findExtraFieldsAsMap(RequestContext context, Long soHeaderId) {
        return repo.findBySoHeaderId(soHeaderId)
                .map(e -> objectMapper.convertValue(
                        objectMapper.convertValue(e, StaSoHeaderExtData.class),
                        Map.class))
                .orElse(Map.of());
    }
}
