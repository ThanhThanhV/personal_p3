package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.condition.sdk.model.Condition;
import com.xdp.condition.sdk.model.ConditionType;
import com.xdp.condition.sdk.repository.ConditionRepo;
import com.xdp.condition.sdk.repository.ConditionTypeRepo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class ConditionService {

    @Autowired
    private ConditionRepo repo;
    @Autowired
    private ConditionTypeRepo conditionTypeRepo;
    @Autowired
    private AsyncConditionFetcher asyncFetcher;
    @Autowired
    private EventService eventService;

    public ConditionDTO findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(Condition.class, id)).toDTO();
    }

    public ConditionDTO create(RequestContext context, ConditionDTO request) {
        valid(context, request);
        Condition condition = Condition.ofCreate(context, request);
        setPath(context, condition);
        repo.save(condition);
        return condition.toDTO();
    }

    public ConditionDTO update(RequestContext context, Long id, ConditionDTO request) {
        valid(context, request);
        Condition condition = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(Condition.class, id));
        boolean check = ObjectUtils.compare(condition.getParentId(), request.getParentId()) != 0;
        condition.setCode(request.getCode());
        condition.setName(request.getName());
        condition.setConditionType(request.getConditionType());
        condition.setApplication(request.getApplication());
        condition.setUpdateBy(context.getRequester());
        condition.setModifiedDate(Instant.now());
        condition.setParentId(request.getParentId());
        condition.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            condition.setStatus(request.getStatus());
        }
        setPath(context, condition);
        repo.save(condition);
        if (check) {
            repo.updatePathByConditionId(context.getCompanyId(), condition.getId());
        }
        return condition.toDTO();
    }

    public Page<ConditionDTO> search(RequestContext context, String application, String conditionType, String search, Integer status, Pageable pageable) {
        if (!search.equals("#")) search = "%" + search + "%";
        return repo.search(context.getCompanyId(), application, conditionType, search, status, pageable);
    }

    public Object getList(RequestContext context, String application, String conditionType, String search, Integer status) throws Exception {
        if (!search.equals("#")) search = "%" + search + "%";
        ConditionType ct = conditionTypeRepo.findByCompanyIdAndCodeAndApplication(context.getCompanyId(), conditionType, application).orElseThrow(() -> new EntityNotFoundException(ConditionType.class));
        if (ct.getSourceType().equals("custom")) {
            return repo.getList(context.getCompanyId(), application, conditionType, search, status);
        } else {
            Map<String, Object> configs = ct.getConfigs();
            String apiCode = MapConditionUtils.getString(configs, "apiCode");
            if (apiCode == null) throw new BusinessException(ConditionConstants.ValidationCode.condition_type_api_code_not_configured);
            try {
                return eventService.getListConditionByEvenCode(context, apiCode);
            } catch (Exception e) {
                log.error("---> ConditionService.getList() FAILED calling apiCode={}: {}", apiCode, e.getMessage(), e);
                throw new BusinessException(ConditionConstants.ValidationCode.condition_type_api_call_failed);
            }
        }
    }

    private void setPath(RequestContext context, Condition condition) {
        if (condition.getParentId() != null) {
            Condition conditionParent = repo.findByCompanyIdAndId(context.getCompanyId(), condition.getParentId()).orElseThrow(() -> new EntityNotFoundException(Condition.class, condition.getParentId()));
            condition.setPath(conditionParent.getPath() + "." + condition.getId());
        } else {
            condition.setPath(condition.getId().toString());
        }
    }

    private void valid(RequestContext context, ConditionDTO request) {
        if (request.getCode() == null) throw new BusinessException(ConditionConstants.ValidationCode.code_invalid);
        if (request.getCode().length() > 255) throw new BusinessException(ConditionConstants.ValidationCode.condition_code_too_long);
        if (request.getName() == null) throw new BusinessException(ConditionConstants.ValidationCode.name_invalid);
        if (request.getName().length() > 255) throw new BusinessException(ConditionConstants.ValidationCode.condition_name_too_long);
        if (request.getDescription() != null && request.getDescription().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.condition_description_too_long);
        if (request.getApplication() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_application);
        if (request.getConditionType() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.condition_type_invalid);
        ConditionType conditionType = conditionTypeRepo.findByCompanyIdAndCodeAndApplication(context.getCompanyId(), request.getConditionType(), request.getApplication()).orElseThrow(() -> new EntityNotFoundException(ConditionType.class));
        if (!conditionType.getSourceType().equals("custom"))
            throw new BusinessException(ConditionConstants.ValidationCode.condition_type_api_cant_not_create);
        if (request.getStatus() != null
                && request.getStatus() != ConditionConstants.ENTITY_ACTIVE
                && request.getStatus() != ConditionConstants.ENTITY_INACTIVE)
            throw new BusinessException(ConditionConstants.ValidationCode.not_support_status);
    }

    private void validCreate(RequestContext context, Long id, ConditionDTO request) {
        valid(context, request);
        if (repo.existsCode(context.getCompanyId(), request.getCode(), id, request.getConditionType(), request.getApplication())) {
            throw new BusinessException(ConditionConstants.ValidationCode.code_is_existed);
        }
    }

    public Map<String, List<ConditionDTO>> getConditionByFieldKeys(
            RequestContext context, Set<String> fieldKeys) {
        long startTime = System.currentTimeMillis();
        log.info("[ConditionService] Starting to fetch conditions for fieldKeys: {}, companyId: {}",
                fieldKeys, context.getCompanyId());
        Map<String, List<ConditionDTO>> result = new ConcurrentHashMap<>();
        // Get condition types
        long dbStartTime = System.currentTimeMillis();
        List<ConditionTypeDTO> listConditionType = conditionTypeRepo.getByFieldKeyActive(context.getCompanyId(), fieldKeys);
        long dbDuration = System.currentTimeMillis() - dbStartTime;
        log.info("[ConditionService] Fetched {} condition types from DB in {}ms",
                listConditionType.size(), dbDuration);
        // Separate API and Custom
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        Set<String> customFieldKeys = new HashSet<>();
        int apiCount = 0;
        for (ConditionTypeDTO conditionType : listConditionType) {
            if ("api".equals(conditionType.getSourceType())) {
                apiCount++;
                log.debug("[ConditionService] Scheduling async API fetch for fieldKey: {}",
                        conditionType.getFieldKey());
                // Async API call
                CompletableFuture<Void> future = asyncFetcher.fetchFromApi(context, conditionType, result);
                futures.add(future);
            } else {
                customFieldKeys.add(conditionType.getFieldKey());
            }
        }
        log.info("[ConditionService] Scheduled {} API calls and {} custom DB queries",
                apiCount, customFieldKeys.size());
        // Async DB call
        if (!customFieldKeys.isEmpty()) {
            log.debug("[ConditionService] Scheduling async DB fetch for custom fieldKeys: {}",
                    customFieldKeys);
            CompletableFuture<Void> dbFuture = asyncFetcher
                    .fetchFromDb(context, customFieldKeys, result);
            futures.add(dbFuture);
        }
        // Wait all
        long waitStartTime = System.currentTimeMillis();
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            long waitDuration = System.currentTimeMillis() - waitStartTime;
            log.info("[ConditionService] All async tasks completed in {}ms", waitDuration);
        } catch (Exception e) {
            log.error("[ConditionService] Error waiting for async tasks", e);
        }
        long totalDuration = System.currentTimeMillis() - startTime;
        log.info("[ConditionService] Completed fetching conditions. Total time: {}ms, Results count: {}",
                totalDuration, result.size());
        // Log summary
        result.forEach((key, conditions) ->
                log.debug("[ConditionService] FieldKey: {} → {} conditions", key, conditions.size())
        );
        return result;
    }
}
