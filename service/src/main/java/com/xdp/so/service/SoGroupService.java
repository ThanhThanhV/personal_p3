package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.projection.SaleGroupResponse;
import com.xdp.so.dto.request.SoGroupRequest;
import com.xdp.so.dto.response.BaseSoGroup;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.model.Involve;
import com.xdp.so.model.SoGroup;
import com.xdp.so.repository.SoGroupRepo;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class SoGroupService {

    @Autowired
    private SoGroupRepo repo;

    @Autowired
    private InvolveService involveService;
    @Autowired
    private ApplicationEventPublisher publisher;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, SoGroupRequest request) {
        repo.findByCompanyIdAndTypeAndCode(context.getCompanyId(), request.getType(), request.getCode()).ifPresent(SoGroup -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_group_exists_code);
        });
    }

    private void valid(SoGroupRequest request) {
        /*if (StringUtils.isEmpty(request.getType())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.SoGroup_type_required);
        }*/
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_group_not_blank_code);
        }
        if (StringUtils.isEmpty(request.getName())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_group_not_blank_name);
        }
    }

    @Transactional
    public SoGroup create(RequestContext context, SoGroupRequest request) {
        valid(request);
        checkExists(context, request);
        SoGroup soGroup = repo.save(SoGroup.of(context, request));
        involveService.saveAll(Involve.of(context, SoGroup.class.getSimpleName(), soGroup.getId(), request.getInvolves()));
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, soGroup));
        sendMd(context, soGroup, ApplicationConstants.CMD_CREATE);
        return soGroup;
    }

    @Transactional
    public SoGroup update(RequestContext context, Long id, SoGroupRequest request) throws Exception {
        SoGroup soGroup = findById(context, id);
        valid(request);
        soGroup.updateFrom(context, request);
        repo.save(soGroup);
        involveService.updateInvolves(context, request);
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, soGroup));
        sendMd(context, soGroup, ApplicationConstants.CMD_UPDATE);
        return soGroup;
    }

    @Transactional
    public SoGroup disable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_INACTIVE);
    }

    @Transactional
    public SoGroup changeStatus(RequestContext context, Long id, Integer status) {
        SoGroup soGroup = findById(context, id);
        soGroup.changeStatus(context, status);
        repo.save(soGroup);
        // publisher.publishEvent(new SyncCouchDBEvent<>(this, soGroup));
        return soGroup;
    }

    @Transactional
    public SoGroup enable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public SoGroup findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(ApplicationConstants.ValidationCode.entity_not_found));
    }

    @Transactional(readOnly = true)
    public Page<SoGroup> search(RequestContext context, BasicSearch search, Pageable pageable) {
        return repo.search(context.getCompanyId(), search.getKeyword(), search.getType(), search.getStatus(), pageable);
    }

    @Transactional(readOnly = true)
    public List<SoGroup> getListByUser(RequestContext context) {
        try (Stream<SoGroup> stream = repo.getListByUser(context.getCompanyId(), context.getRequester())) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<SaleGroupResponse> getListBy(RequestContext context) {
        try (Stream<SaleGroupResponse> stream = repo.getListBy(context.getCompanyId())) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<SoGroup> findByParentId(RequestContext context, Long parentId) {
        return repo.findByCompanyIdAndParentIdAndStatus(context.getCompanyId(), parentId, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<BaseSoGroup> findByIds(RequestContext context, Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        try (Stream<BaseSoGroup> stream = repo.findByIds(context.getCompanyId(), ids)) {
            return stream.collect(Collectors.toList());
        }
    }


    @Transactional(readOnly = true)
    public List<String> getCodes(RequestContext context, String type, Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }
        return repo.getCode(context.getCompanyId(), type, codes);
    }

    @Transactional(readOnly = true)
    public List<SoGroup> getByCodes(RequestContext context, String type, Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }
        try (Stream<SoGroup> stream = repo.getGroupByCodes(context.getCompanyId(), type, codes)) {
            return stream.collect(Collectors.toList());
        }
    }


    @Transactional
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, String type, List<SoGroupRequest> SoGroupRequests) throws Exception {
        Map<String, Object> result = new HashMap<>();
        List<SoGroup> created = new ArrayList<>();
        List<SoGroup> updated = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (SoGroupRequest request : SoGroupRequests) {
            try {
                request.setType(type);
                if (forceUpdate) {
                    // Try to find existing by code and type
                    Optional<SoGroup> existing = repo.findByCompanyIdAndTypeAndCode(requestContext.getCompanyId(), type, request.getCode());
                    if (existing.isPresent()) {
                        SoGroup SoGroup = existing.get();
                        SoGroup.updateFrom(requestContext, request);
                        updated.add(repo.save(SoGroup));
                    } else {
                        created.add(repo.save(SoGroup.of(requestContext, request)));
                    }
                } else {
                    created.add(repo.save(SoGroup.of(requestContext, request)));
                }
            } catch (Exception e) {
                log.error("Error importing SoGroup: {}", request.getCode(), e);
                errors.add("Error importing " + request.getCode() + ": " + e.getMessage());
            }
        }


        result.put("created", created.size());
        result.put("updated", updated.size());
        result.put("errors", errors);
        return result;
    }

    private void sendMd(RequestContext context, SoGroup soGroup, String action) {
        try {
            EventRequest<Map<String, Object>> eventRequest = new EventRequest<>();
            Map<String, Object> payload = new HashMap<>();
            Map<String, Object> itemInfo = MapUtils.toMap(soGroup);
            payload.put("sales-group", itemInfo);
            payload.put("action", action);
            payload.put("entity", "sales-group");
            payload.put("uid", soGroup.getCreateBy() != null ? soGroup.getCreateBy() : "system");
            eventRequest.setPayload(payload);
            eventRequest.setCompanyId(context.getCompanyId());
            eventRequest.setEvent("sync-entity");
            StaticContextAccessor.getBean(EventPublish.class).publish("md-service", context.getCompanyId(), eventRequest);
            log.info("--------> eventRequest: {}", eventRequest);
        } catch (Exception ignored) {
            log.error("Error sending MD event for sale org: {}", soGroup.getId(), ignored);
        }
    }
}
