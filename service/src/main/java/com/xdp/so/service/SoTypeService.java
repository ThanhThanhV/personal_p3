package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MessageContext;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.request.TypeRequest;
import com.xdp.so.dto.response.BaseType;
import com.xdp.so.dto.response.TypeResponse;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.factory.SoTypeExtensionFactory;
import com.xdp.so.model.SoType;
import com.xdp.so.repository.SoTypeRepo;
import com.xdp.so.utils.ApplicationConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
@RequiredArgsConstructor
public class SoTypeService {

    @Autowired
    private SoTypeRepo repo;

    final SoTypeExtensionFactory soTypeExtFactory;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, TypeRequest request) {
        repo.findByCompanyIdAndCode(context.getCompanyId(), request.getCode()).ifPresent(soType -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_type_exists_code);
        });
    }

    private void valid(TypeRequest request) {
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_type_not_blank_code);
        }
        if (StringUtils.isEmpty(request.getName())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_type_not_blank_name);
        }
    }

    @Transactional
    public SoType create(RequestContext context, TypeRequest request) {
        valid(request);
        checkExists(context, request);
        SoType soType = repo.save(SoType.of(context, request));
        soTypeExtFactory.get(context.getCompanyId())
                .afterSave(context, soType.getCode(), request.getExtData());
        sendMd(context, soType, ApplicationConstants.CMD_CREATE);
        return soType;
    }

    @Transactional
    public SoType update(RequestContext context, Long id, TypeRequest request) throws Exception {
        SoType soType = findById(context, id);
        valid(request);
        soType.updateFrom(context, request);
        SoType updatedSoType = repo.save(soType);
        soTypeExtFactory.get(context.getCompanyId())
                .afterSave(context, soType.getCode(), request.getExtData());
        sendMd(context, soType, ApplicationConstants.CMD_UPDATE);
        return updatedSoType;
    }

    @Transactional
    public SoType disable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_INACTIVE);
    }

    @Transactional
    public SoType changeStatus(RequestContext context, Long id, Integer status) {
        SoType soType = findById(context, id);
        soType.changeStatus(context, status);
        return repo.save(soType);
    }

    @Transactional
    public SoType enable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public SoType findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(SoType.class, id));
    }

    /** Dùng cho GET /type/{id} — trả kèm extData của module (Stavian: itemCategoryIds...). */
    @Transactional(readOnly = true)
    public TypeResponse getById(RequestContext context, Long id) {
        SoType soType = findById(context, id);
        Map<String, Object> extra = soTypeExtFactory.get(context.getCompanyId())
                .loadExtraFields(context, soType.getCode());
        return TypeResponse.of(soType, extra);
    }

    @Transactional(readOnly = true)
    public List<BaseType> findByIds(RequestContext context, Set<Long> ids) {
        try (Stream<BaseType> stream = repo.findByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public Page<SoType> searchPage(RequestContext context, BasicSearch search, Pageable pageable) {
        return repo.searchPage(context.getCompanyId(), search.getKeyword(), search.getStatus(), pageable);
    }

    @Transactional(readOnly = true)
    public List<SoType> getList(RequestContext context, BasicSearch search) {
        return repo.getList(context.getCompanyId(), search.getKeyword(), search.getStatus());
    }

    private void sendMd(RequestContext context, SoType soType, String action) {
        try {
            EventRequest<Map<String, Object>> eventRequest = new EventRequest<>();
            Map<String, Object> payload = new HashMap<>();
            Map<String, Object> itemInfo = MapUtils.toMap(soType);
            payload.put("so-type", itemInfo);
            payload.put("action", action);
            payload.put("entity", "so-type");
            payload.put("uid", soType.getCreateBy() != null ? soType.getCreateBy() : "system");
            eventRequest.setPayload(payload);
            eventRequest.setCompanyId(context.getCompanyId());
            eventRequest.setEvent("sync-entity");
            StaticContextAccessor.getBean(EventPublish.class).publish("md-service", context.getCompanyId(), eventRequest);
            log.info("--------> eventRequest: {}", eventRequest);
        } catch (Exception ignored) {
            log.error("Error sending MD event for so type: {}", soType.getId(), ignored);
        }
    }

    @Transactional
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, List<TypeRequest> soTypeRequests) throws Exception {
        List<SoType> soTypes = new ArrayList<>();
        Map<String, TypeRequest> groupByCode = soTypeRequests.stream().filter(item -> item.getCode() != null).collect(Collectors.toMap(TypeRequest::getCode, item -> item));
        Map<String, SoType> exitsList;
        try (Stream<SoType> stream = repo.getTypeByCodes(requestContext.getCompanyId(), groupByCode.keySet())) {
            exitsList = stream.collect(Collectors.toMap(SoType::getCode, st -> st));
        }
        Map<String, Object> errors = validate(requestContext, forceUpdate, soTypeRequests, exitsList);
        if (errors != null && !errors.isEmpty()) {
            return Map.of("errors", errors);
        }
        if (forceUpdate) {
            if (exitsList != null) {
                exitsList.forEach((code, soTypeExits) -> {
                    soTypeExits.updateFrom(requestContext, groupByCode.get(code));
                    soTypes.add(soTypeExits);
                    groupByCode.remove(soTypeExits.getCode());
                });
            }
        }
        soTypes.addAll(SoType.of(requestContext, groupByCode.values().stream().toList()));
        repo.saveAll(soTypes);
        // Publish events for each created/updated so type
        soTypes.forEach(soType -> {
            sendMd(requestContext, soType, forceUpdate ? ApplicationConstants.CMD_UPDATE : ApplicationConstants.CMD_CREATE);
        });
        return Map.of();
    }

    public Map<String, Object> validate(RequestContext context, boolean forceUpdate, List<TypeRequest> requests, Map<String, SoType> groupByCode) {
        Map<String, Object> errors = new ConcurrentHashMap<>();
        requests.forEach(request -> {
            Map<String, Object> error = valid(context, forceUpdate, request, groupByCode.keySet());
            if (error != null) {
                errors.put(request.getId().toString(), error);
            }
        });
        return errors;
    }

    public Map<String, Object> valid(RequestContext context, boolean forceUpdate, TypeRequest request, Set<String> codeExist) {
        Map<String, Object> error = new ConcurrentHashMap<>();
        if (StringUtils.isEmpty(request.getCode())) {
            error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.so_type_not_blank_code.getMsg()));
        } else {
            if (forceUpdate && codeExist.contains(request.getCode())) {
                error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.so_type_exists_code.getMsg()));
            }
        }
        if (StringUtils.isEmpty(request.getName())) {
            error.put("name", MessageContext.getMessage(ApplicationConstants.ValidationCode.so_type_not_blank_name.getMsg()));
        }

        if (!error.isEmpty()) {
            return error;
        }
        return null;
    }
}

