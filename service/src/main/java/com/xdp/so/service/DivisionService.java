package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MessageContext;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.request.DivisionRequest;
import com.xdp.so.dto.response.BaseSoGroup;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.model.Division;
import com.xdp.so.repository.DivisionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.scm_so.sdk.utils.MapUtils;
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
public class DivisionService {

    @Autowired
    private DivisionRepo repo;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, DivisionRequest request) {
        repo.findByCompanyIdAndTypeAndCode(context.getCompanyId(), request.getType(), request.getCode()).ifPresent(division -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_exists_code);
        });
    }

    private void valid(DivisionRequest request) {
        if (StringUtils.isEmpty(request.getType())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_not_blank_type);
        }
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_not_blank_code);
        }
        if (StringUtils.isEmpty(request.getName())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_not_blank_name);
        }
    }

    @Transactional
    public Division create(RequestContext context, DivisionRequest request) {
        valid(request);
        checkExists(context, request);
        Division division = repo.save(Division.of(context, request));
        sendMd(context, division, ApplicationConstants.CMD_CREATE);
        return division;
    }

    @Transactional
    public Division update(RequestContext context, Long id, DivisionRequest request) throws Exception {
        Division division = findById(context, id);
        valid(request);
        division.updateFrom(context, request);
        Division updatedDivision = repo.save(division);
        sendMd(context, division, ApplicationConstants.CMD_UPDATE);
        return updatedDivision;
    }

    @Transactional
    public Division disable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_INACTIVE);
    }

    @Transactional
    public Division changeStatus(RequestContext context, Long id, Integer status) {
        Division division = findById(context, id);
        division.changeStatus(context, status);
        return repo.save(division);
    }

    @Transactional
    public Division enable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public Division findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(Division.class, id));
    }

    @Transactional(readOnly = true)
    public List<BaseSoGroup> findByIds(RequestContext context, Set<Long> ids) {
        try (Stream<BaseSoGroup> stream = repo.findByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public Page<Division> findByType(RequestContext context, String type, String keyword, Integer status, Pageable pageable) {
        return repo.findByCompanyId(context.getCompanyId(), keyword, status, type, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Division> getAll(RequestContext context, BasicSearch search, Pageable pageable) {
        return repo.findByCompanyId(context.getCompanyId(), search.getKeyword(), search.getStatus(), "#", pageable);
    }

    private void sendMd(RequestContext context, Division division, String action) {
        try {
            EventRequest<Map<String, Object>> eventRequest = new EventRequest<>();
            Map<String, Object> payload = new HashMap<>();
            Map<String, Object> itemInfo = MapUtils.toMap(division);
            payload.put("division", itemInfo);
            payload.put("action", action);
            payload.put("entity", "division");
            payload.put("uid", division.getCreateBy() != null ? division.getCreateBy() : "system");
            eventRequest.setPayload(payload);
            eventRequest.setCompanyId(context.getCompanyId());
            eventRequest.setEvent("sync-entity");
            StaticContextAccessor.getBean(EventPublish.class).publish("md-service", context.getCompanyId(), eventRequest);
            log.info("--------> eventRequest: {}", eventRequest);
        } catch (Exception ignored) {
            log.error("Error sending MD event for division: {}", division.getId(), ignored);
        }
    }

    @Transactional
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, String type, List<DivisionRequest> divisionRequests) throws Exception {
        List<Division> divisions = new ArrayList<>();
        Map<String, DivisionRequest> groupByCode = divisionRequests.stream().filter(item -> item.getCode() != null).collect(Collectors.toMap(DivisionRequest::getCode, item -> item));
        Map<String, Division> exitsList;
        try (Stream<Division> stream = repo.getDivisionByCodes(requestContext.getCompanyId(), type, groupByCode.keySet())) {
            exitsList = stream.collect(Collectors.toMap(Division::getCode, dc -> dc));
        }
        Map<String, Object> errors = validate(requestContext, forceUpdate, divisionRequests, exitsList);
        if (errors != null && !errors.isEmpty()) {
            return Map.of("errors", errors);
        }
        if (forceUpdate) {
            if (exitsList != null) {
                exitsList.forEach((code, divisionExits) -> {
                    divisionExits.updateFrom(requestContext, groupByCode.get(code));
                    divisions.add(divisionExits);
                    groupByCode.remove(divisionExits.getCode());
                });
            }
        }
        divisions.addAll(Division.of(requestContext, type, groupByCode.values().stream().toList()));
        repo.saveAll(divisions);
        // Publish events for each created/updated division
        divisions.forEach(division -> {
            sendMd(requestContext, division, forceUpdate ? ApplicationConstants.CMD_UPDATE : ApplicationConstants.CMD_CREATE);
        });
        return Map.of();
    }

    public Map<String, Object> validate(RequestContext context, boolean forceUpdate, List<DivisionRequest> requests, Map<String, Division> groupByCode) {
        Map<String, Object> errors = new ConcurrentHashMap<>();
        requests.forEach(request -> {
            Map<String, Object> error = valid(context, forceUpdate, request, groupByCode.keySet());
            if (error != null) {
                errors.put(request.getId().toString(), error);
            }
        });
        return errors;
    }

    public Map<String, Object> valid(RequestContext context, boolean forceUpdate, DivisionRequest request, Set<String> codeExist) {
        Map<String, Object> error = new ConcurrentHashMap<>();
        if (StringUtils.isEmpty(request.getCode())) {
            error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_not_blank_code.getMsg()));
        } else {
            if (forceUpdate && codeExist.contains(request.getCode())) {
                error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_exists_code.getMsg()));
            }
        }
        if (StringUtils.isEmpty(request.getName())) {
            error.put("name", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_not_blank_name.getMsg()));
        }

        if (!error.isEmpty()) {
            return error;
        }
        return null;
    }
}

