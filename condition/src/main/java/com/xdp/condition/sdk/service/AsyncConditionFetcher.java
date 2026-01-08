package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.condition.sdk.repository.ConditionRepo;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class AsyncConditionFetcher {
    @Autowired
    private EventService eventService;

    @Autowired
    private ConditionRepo repo;

    @Async
    public CompletableFuture<Void> fetchFromApi(
            RequestContext context,
            ConditionTypeDTO conditionType,
            Map<String, List<ConditionDTO>> result) {

        String fieldKey = conditionType.getFieldKey();
        long startTime = System.currentTimeMillis();

        log.info("[AsyncFetcher-API] Starting API fetch for fieldKey: {}, thread: {}",
                fieldKey, Thread.currentThread().getName());

        Map<String, Object> configs = conditionType.getConfigs();
        String apiCode = MapConditionUtils.getString(configs, "apiCode");

        if (apiCode == null) {
            log.warn("[AsyncFetcher-API] Missing apiCode for fieldKey: {}", fieldKey);
            result.put(fieldKey, Collections.emptyList());
            return CompletableFuture.completedFuture(null);
        }

        try {
            log.debug("[AsyncFetcher-API] Calling eventService with apiCode: {} for fieldKey: {}",
                    apiCode, fieldKey);

            List<ConditionDTO> conditions = eventService.getListConditionByEvenCode(
                    context.getCompanyId(),
                    context.getRequester(),
                    apiCode
            );

            long duration = System.currentTimeMillis() - startTime;
            log.info("[AsyncFetcher-API] Successfully fetched {} conditions for fieldKey: {} (apiCode: {}) in {}ms",
                    conditions.size(), fieldKey, apiCode, duration);

            result.put(fieldKey, conditions);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[AsyncFetcher-API] Failed to fetch conditions for fieldKey: {} (apiCode: {}) after {}ms - Error: {}",
                    fieldKey, apiCode, duration, e.getMessage(), e);
            result.put(fieldKey, Collections.emptyList());
        }

        return CompletableFuture.completedFuture(null);
    }

    @Async
    public CompletableFuture<Void> fetchFromDb(
            RequestContext context,
            Set<String> customFieldKeys,
            Map<String, List<ConditionDTO>> result) {

        long startTime = System.currentTimeMillis();

        log.info("[AsyncFetcher-DB] Starting DB fetch for {} custom fieldKeys: {}, thread: {}",
                customFieldKeys.size(), customFieldKeys, Thread.currentThread().getName());

        try {
            List<ConditionDTO> customConditions = repo.getByFieldKeyAvailable(
                    context.getCompanyId(),
                    customFieldKeys
            );

            long duration = System.currentTimeMillis() - startTime;
            log.info("[AsyncFetcher-DB] Successfully fetched {} custom conditions in {}ms",
                    customConditions.size(), duration);

            // Group by fieldKey
            Map<String, Long> countByFieldKey = new HashMap<>();
            customConditions.forEach(condition -> {
                result.computeIfAbsent(condition.getFieldKey(), k -> new ArrayList<>())
                        .add(condition);
                countByFieldKey.merge(condition.getFieldKey(), 1L, Long::sum);
            });

            // Log distribution
            countByFieldKey.forEach((fieldKey, count) ->
                    log.debug("[AsyncFetcher-DB] FieldKey: {} → {} conditions", fieldKey, count)
            );

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[AsyncFetcher-DB] Failed to fetch custom conditions after {}ms - Error: {}",
                    duration, e.getMessage(), e);
        }

        return CompletableFuture.completedFuture(null);
    }
}
