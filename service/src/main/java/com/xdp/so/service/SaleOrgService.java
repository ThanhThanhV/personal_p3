package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MessageContext;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_so.sdk.dto.SaleOrgDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.projection.SaleOrgResponse;
import com.xdp.so.dto.request.SaleOrgRequest;
import com.xdp.so.dto.response.BaseSoOrg;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.model.SaleOrg;
import com.xdp.so.repository.SaleOrgRepo;
import com.xdp.so.utils.ApplicationConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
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
public class SaleOrgService {

    @Autowired
    private SaleOrgRepo repo;
    @Autowired
    private ApplicationEventPublisher publisher;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, SaleOrgRequest request) {
        repo.findByCompanyIdAndTypeAndCode(context.getCompanyId(), request.getType(), request.getCode()).ifPresent(saleOrg -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.sale_org_exists_code);
        });
    }

    private void valid(SaleOrgRequest request) {
        if (StringUtils.isEmpty(request.getType())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.sale_org_not_blank_type);
        }
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.sale_org_not_blank_code);
        }
        if (StringUtils.isEmpty(request.getName())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.sale_org_not_blank_name);
        }
    }

    @Transactional
    public SaleOrg create(RequestContext context, SaleOrgRequest request) {
        valid(request);
        checkExists(context, request);
        SaleOrg saleOrg = repo.save(SaleOrg.of(context, request));
        sendMd(context, saleOrg, ApplicationConstants.CMD_CREATE);
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, saleOrg));
        return saleOrg;
    }

    @Transactional
    public SaleOrg update(RequestContext context, Long id, SaleOrgRequest request) throws Exception {
        SaleOrg saleOrg = findById(context, id);
        valid(request);
        saleOrg.updateFrom(context, request);
        SaleOrg updatedSaleOrg = repo.save(saleOrg);
        sendMd(context, saleOrg, ApplicationConstants.CMD_UPDATE);
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, saleOrg));
        return updatedSaleOrg;
    }

    @Transactional
    public SaleOrg disable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_INACTIVE);
    }

    @Transactional
    public SaleOrg changeStatus(RequestContext context, Long id, Integer status) {
        SaleOrg saleOrg = findById(context, id);
        saleOrg.changeStatus(context, status);
        repo.save(saleOrg);
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, saleOrg));
        return saleOrg;
    }

    @Transactional
    public SaleOrg enable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public SaleOrg findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(SaleOrg.class, id));
    }

    @Transactional(readOnly = true)
    public List<BaseSoOrg> findByIds(RequestContext context, Set<Long> ids) {
        try (Stream<BaseSoOrg> stream = repo.findByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public Page<SaleOrg> findByType(RequestContext context, String type, String keyword, Integer status, Pageable pageable) {
        return repo.search(context.getCompanyId(), keyword, status, type, pageable);
    }

    @Transactional(readOnly = true)
    public Page<SaleOrg> search(RequestContext context, BasicSearch search, Pageable pageable) {
        return repo.search(context.getCompanyId(), search.getKeyword(), search.getStatus(), "#", pageable);
    }

    @Transactional(readOnly = true)
    public List<SaleOrgResponse> getListByUser(RequestContext context) {
        try (Stream<SaleOrgResponse> stream = repo.getListByUser(context.getCompanyId(), context.getRequester())) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<SaleOrgResponse> getListBy(RequestContext context) {
        try (Stream<SaleOrgResponse> stream = repo.getListBy(context.getCompanyId())) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<SaleOrg> getList(RequestContext context, BasicSearch search) {
        return repo.getList(context.getCompanyId(), search.getKeyword(), search.getStatus(), "#");
    }

    @Transactional(readOnly = true)
    public List<SaleOrgDTO> getListBase(RequestContext context, Integer status, String type) {
        return repo.getListBase(context.getCompanyId(), status, type);
    }

    private void sendMd(RequestContext context, SaleOrg saleOrg, String action) {
        try {
            EventRequest<Map<String, Object>> eventRequest = new EventRequest<>();
            Map<String, Object> payload = new HashMap<>();
            Map<String, Object> itemInfo = MapUtils.toMap(saleOrg);
            payload.put("sale-org", itemInfo);
            payload.put("action", action);
            payload.put("entity", "sale-org");
            payload.put("uid", saleOrg.getCreateBy() != null ? saleOrg.getCreateBy() : "system");
            eventRequest.setPayload(payload);
            eventRequest.setCompanyId(context.getCompanyId());
            eventRequest.setEvent("sync-entity");
            StaticContextAccessor.getBean(EventPublish.class).publish("md-service", context.getCompanyId(), eventRequest);
            log.info("--------> eventRequest: {}", eventRequest);
        } catch (Exception ignored) {
            log.error("Error sending MD event for sale org: {}", saleOrg.getId(), ignored);
        }
    }

    @Transactional
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, String type, List<SaleOrgRequest> saleOrgRequests) throws Exception {
        List<SaleOrg> saleOrgs = new ArrayList<>();
        Map<String, SaleOrgRequest> groupByCode = saleOrgRequests.stream().filter(item -> item.getCode() != null).collect(Collectors.toMap(SaleOrgRequest::getCode, item -> item));
        Map<String, SaleOrg> exitsList;
        try (Stream<SaleOrg> stream = repo.getSaleOrgByCodes(requestContext.getCompanyId(), type, groupByCode.keySet())) {
            exitsList = stream.collect(Collectors.toMap(SaleOrg::getCode, so -> so));
        }
        Map<String, Object> errors = validate(requestContext, forceUpdate, saleOrgRequests, exitsList);
        if (errors != null && !errors.isEmpty()) {
            return Map.of("errors", errors);
        }
        if (forceUpdate) {
            if (exitsList != null) {
                exitsList.forEach((code, saleOrgExits) -> {
                    saleOrgExits.updateFrom(requestContext, groupByCode.get(code));
                    saleOrgs.add(saleOrgExits);
                    groupByCode.remove(saleOrgExits.getCode());
                });
            }
        }
        saleOrgs.addAll(SaleOrg.of(requestContext, type, groupByCode.values().stream().toList()));
        repo.saveAll(saleOrgs);
        // Publish events for each created/updated sale org
        saleOrgs.forEach(saleOrg -> {
            sendMd(requestContext, saleOrg, forceUpdate ? ApplicationConstants.CMD_UPDATE : ApplicationConstants.CMD_CREATE);
        });
        return Map.of();
    }

    public Map<String, Object> validate(RequestContext context, boolean forceUpdate, List<SaleOrgRequest> requests, Map<String, SaleOrg> groupByCode) {
        Map<String, Object> errors = new ConcurrentHashMap<>();
        requests.forEach(request -> {
            Map<String, Object> error = valid(context, forceUpdate, request, groupByCode.keySet());
            if (error != null) {
                errors.put(request.getId().toString(), error);
            }
        });
        return errors;
    }

    public Map<String, Object> valid(RequestContext context, boolean forceUpdate, SaleOrgRequest request, Set<String> codeExist) {
        Map<String, Object> error = new ConcurrentHashMap<>();
        if (StringUtils.isEmpty(request.getCode())) {
            error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.sale_org_not_blank_code.getMsg()));
        } else {
            if (forceUpdate && codeExist.contains(request.getCode())) {
                error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.sale_org_exists_code.getMsg()));
            }
        }
        if (StringUtils.isEmpty(request.getName())) {
            error.put("name", MessageContext.getMessage(ApplicationConstants.ValidationCode.sale_org_not_blank_name.getMsg()));
        }

        if (!error.isEmpty()) {
            return error;
        }
        return null;
    }
}

