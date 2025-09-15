package com.xdp.so.service;

import com.xdp.so.dto.RequestContext;
import com.xdp.so.dto.request.PurGroupRequest;
import com.xdp.so.dto.response.BasePurGroup;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.model.Division;
import com.xdp.so.repository.DivisionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MessageContext;
import com.xdp.lib.utils.StaticContextAccessor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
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
    public void checkExists(RequestContext context, PurGroupRequest request) {
        repo.findByCompanyIdAndTypeAndCode(context.getCompanyId(), request.getType(), request.getCode()).ifPresent(division -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_type_code_exits);
        });
    }

    private void valid(PurGroupRequest request) {
        if (StringUtils.isEmpty(request.getType())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_type_required);
        }
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.division_code_required);
        }
    }

    @Transactional
    public Division create(RequestContext context, PurGroupRequest request) {
        valid(request);
        checkExists(context, request);
        Division division = repo.save(Division.of(context, request));
        sendMd(context, division, ApplicationConstants.CMD_CREATE);
        return division;
    }

    @Transactional
    public Division update(RequestContext context, Long id, PurGroupRequest request) throws Exception {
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
        Division updatedDivision = repo.save(division);
        return updatedDivision;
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
    public Stream<BasePurGroup> findByIds(RequestContext context, Set<Long> ids) {
        return repo.findByIds(context.getCompanyId(), ids);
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
            payload.put("scm-division", itemInfo);
            payload.put("action", action);
            payload.put("entity", "scm-division");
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
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, String type, List<PurGroupRequest> divisionRequests) throws Exception {
        List<Division> divisions = new ArrayList<>();
        Map<String, PurGroupRequest> groupByCode = divisionRequests.stream().filter(item -> item.getCode() != null).collect(Collectors.toMap(PurGroupRequest::getCode, item -> item));
        Map<String, Division> exitsList = repo.getDivisionByCodes(requestContext.getCompanyId(), type, groupByCode.keySet()).collect(Collectors.toMap(Division::getCode, dc -> dc));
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

    public Map<String, Object> validate(RequestContext context, boolean forceUpdate, List<PurGroupRequest> requests, Map<String, Division> groupByCode) {
        Map<String, Object> errors = new ConcurrentHashMap<>();
        requests.forEach(request -> {
            Map<String, Object> error = valid(context, forceUpdate, request, groupByCode.keySet());
            if (error != null) {
                errors.put(request.getId().toString(), error);
            }
        });
        return errors;
    }

    public Map<String, Object> valid(RequestContext context, boolean forceUpdate, PurGroupRequest request, Set<String> codeExist) {
        Map<String, Object> error = new ConcurrentHashMap<>();
        if (StringUtils.isEmpty(request.getCode())) {
            error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_code_required.getMsg()));
        } else {
            if (forceUpdate && codeExist.contains(request.getCode())) {
                error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_type_code_exits.getMsg()));
            }
        }
        if (StringUtils.isEmpty(request.getName())) {
            error.put("name", MessageContext.getMessage(ApplicationConstants.ValidationCode.division_name_required.getMsg()));
        }

        if (!error.isEmpty()) {
            return error;
        }
        return null;
    }
}

