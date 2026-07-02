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

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StaSoTransactionExtService {

    /** status active cho side-car (stavian không depend service nên không dùng ApplicationConstants). */
    private static final int STATUS_ACTIVE = 1;

    final StaSoTransactionExtRepo repo;
    final StaSoHeaderExtRepo headerExtRepo;
    final ObjectMapper objectMapper;

    @Transactional
    public void upsertWithHeaderDefaults(RequestContext context, Long soHeaderId, Long soTransactionId, Map<String, Object> extData) {
        Map<String, Object> merged = new HashMap<>(extData == null ? Map.of() : extData);
        headerExtRepo.findBySoHeaderId(soHeaderId).ifPresent(headerExt ->
                applyHeaderDefaults(merged, headerExt));

        StaSoTransactionExt entity = repo.findBySoTransactionId(soTransactionId).orElseGet(() -> {
            StaSoTransactionExt e = new StaSoTransactionExt();
            e.setId(SnowflakeId.getInstance().nextId());
            e.setSoTransactionId(soTransactionId);
            e.setCompanyId(context.getCompanyId());
            e.setCreateBy(context.getRequester());
            e.setCreateDate(context.getRequestTime());
            e.setStatus(STATUS_ACTIVE);
            return e;
        });
        try {
            StaSoTransactionExtData data = objectMapper.convertValue(merged, StaSoTransactionExtData.class);
            objectMapper.updateValue(entity, data);
        } catch (Exception e) {
            throw new BusinessException("Failed to map extData to StaSoTransactionExt: " + e.getMessage());
        }
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());
        repo.save(entity);
    }

    private void applyHeaderDefaults(Map<String, Object> extData, StaSoHeaderExt headerExt) {
        putIfAbsent(extData, "originPointCode", headerExt.getOriginPointCode());
        putIfAbsent(extData, "destinationPointCode", headerExt.getDestinationPointCode());
        putIfAbsent(extData, "firstDeliveryDate", headerExt.getFirstDeliveryDate());
        putIfAbsent(extData, "lastDeliveryDate", headerExt.getLastDeliveryDate());
        putIfAbsent(extData, "latestShippingDate", headerExt.getLatestShippingDate());
    }

    private void putIfAbsent(Map<String, Object> extData, String key, Object headerValue) {
        Object current = extData.get(key);
        boolean blank = current == null || (current instanceof String s && s.isBlank());
        if (blank && headerValue != null) {
            extData.put(key, headerValue);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findExtraFieldsAsMap(RequestContext context, Long soTransactionId) {
        return repo.findBySoTransactionId(soTransactionId)
                .map(e -> objectMapper.convertValue(
                        objectMapper.convertValue(e, StaSoTransactionExtData.class),
                        Map.class))
                .orElse(Map.of());
    }

    /** Hard-delete — luồng V2 xóa dòng SoTransaction là DELETE cứng, không phải đổi status (khác header). */
    @Transactional
    public void delete(RequestContext context, Long soTransactionId) {
        repo.findBySoTransactionId(soTransactionId).ifPresent(repo::delete);
    }
}
