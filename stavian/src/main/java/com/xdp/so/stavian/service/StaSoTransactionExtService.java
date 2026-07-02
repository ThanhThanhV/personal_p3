package com.xdp.so.stavian.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.stavian.dto.StaSoTransactionExtData;
import com.xdp.so.stavian.model.StaSoHeaderExt;
import com.xdp.so.stavian.model.StaSoTransactionExt;
import com.xdp.so.stavian.repository.StaSoHeaderExtRepo;
import com.xdp.so.stavian.repository.StaSoTransactionExtRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StaSoTransactionExtService {

    /** status active cho side-car (stavian không depend service nên không dùng ApplicationConstants). */
    private static final int STATUS_ACTIVE = 1;

    final StaSoTransactionExtRepo repo;
    final StaSoHeaderExtRepo headerExtRepo;
    final ObjectMapper objectMapper;

    /**
     * Upsert theo batch cho toàn bộ dòng của 1 header trong 1 lần persistAll — 1 query đọc header ext
     * (dùng chung cho mọi dòng, thay vì lặp lại N lần), 1 query đọc các row dòng đã tồn tại, 1 saveAll.
     */
    @Transactional
    public void upsertAllWithHeaderDefaults(RequestContext context, Long soHeaderId, Map<Long, Map<String, Object>> extDataByTransactionId) {
        if (extDataByTransactionId == null || extDataByTransactionId.isEmpty()) {
            return;
        }

        Map<String, Object> headerDefaults = headerExtRepo.findBySoHeaderId(soHeaderId)
                .map(this::toHeaderDefaultsMap)
                .orElse(Map.of());

        Map<Long, StaSoTransactionExt> existingByTransactionId = repo.findBySoTransactionIdIn(extDataByTransactionId.keySet())
                .stream()
                .collect(Collectors.toMap(StaSoTransactionExt::getSoTransactionId, e -> e));

        List<StaSoTransactionExt> toSave = new ArrayList<>();
        extDataByTransactionId.forEach((soTransactionId, extData) -> {
            Map<String, Object> merged = new HashMap<>(extData == null ? Map.of() : extData);
            headerDefaults.forEach((key, value) -> putIfAbsent(merged, key, value));

            StaSoTransactionExt entity = existingByTransactionId.getOrDefault(soTransactionId, newEntity(context, soTransactionId));
            try {
                StaSoTransactionExtData data = objectMapper.convertValue(merged, StaSoTransactionExtData.class);
                objectMapper.updateValue(entity, data);
            } catch (Exception e) {
                throw new BusinessException("Failed to map extData to StaSoTransactionExt: " + e.getMessage());
            }
            entity.setUpdateBy(context.getRequester());
            entity.setModifiedDate(context.getRequestTime());
            toSave.add(entity);
        });
        repo.saveAll(toSave);
    }

    private StaSoTransactionExt newEntity(RequestContext context, Long soTransactionId) {
        StaSoTransactionExt e = new StaSoTransactionExt();
        e.setId(SnowflakeId.getInstance().nextId());
        e.setSoTransactionId(soTransactionId);
        e.setCompanyId(context.getCompanyId());
        e.setCreateBy(context.getRequester());
        e.setCreateDate(context.getRequestTime());
        e.setStatus(STATUS_ACTIVE);
        return e;
    }

    private Map<String, Object> toHeaderDefaultsMap(StaSoHeaderExt headerExt) {
        Map<String, Object> defaults = new HashMap<>();
        defaults.put("originPointCode", headerExt.getOriginPointCode());
        defaults.put("destinationPointCode", headerExt.getDestinationPointCode());
        defaults.put("firstDeliveryDate", headerExt.getFirstDeliveryDate());
        defaults.put("lastDeliveryDate", headerExt.getLastDeliveryDate());
        defaults.put("latestShippingDate", headerExt.getLatestShippingDate());
        return defaults;
    }

    private void putIfAbsent(Map<String, Object> extData, String key, Object headerValue) {
        Object current = extData.get(key);
        boolean blank = current == null || (current instanceof String s && s.isBlank());
        if (blank && headerValue != null) {
            extData.put(key, headerValue);
        }
    }

    /** Đọc theo batch — 1 query cho toàn bộ soTransactionId thay vì N query riêng lẻ. */
    @Transactional(readOnly = true)
    public Map<Long, Map<String, Object>> findExtraFieldsAsMapBatch(RequestContext context, Collection<Long> soTransactionIds) {
        if (soTransactionIds == null || soTransactionIds.isEmpty()) {
            return Map.of();
        }
        return repo.findBySoTransactionIdIn(soTransactionIds).stream()
                .collect(Collectors.toMap(
                        StaSoTransactionExt::getSoTransactionId,
                        e -> objectMapper.convertValue(objectMapper.convertValue(e, StaSoTransactionExtData.class), Map.class)
                ));
    }

    /** Hard-delete theo batch (1 câu DELETE ... IN) — luồng V2 xóa dòng SoTransaction là DELETE cứng, khác header. */
    @Transactional
    public void deleteAll(RequestContext context, Collection<Long> soTransactionIds) {
        if (soTransactionIds == null || soTransactionIds.isEmpty()) {
            return;
        }
        repo.deleteAllBySoTransactionIdIn(soTransactionIds);
    }
}
