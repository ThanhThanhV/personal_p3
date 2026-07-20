package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MessageContext;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.request.DistributionChannelRequest;
import com.xdp.so.dto.response.BaseDistributionChannel;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.model.DistributionChannel;
import com.xdp.so.repository.DistributionChannelRepo;
import com.xdp.so.utils.ApplicationConstants;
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
public class DistributionChannelService {

    @Autowired
    private DistributionChannelRepo repo;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, DistributionChannelRequest request) {
        repo.findByCompanyIdAndTypeAndCode(context.getCompanyId(), request.getType(), request.getCode()).ifPresent(distributionChannel -> {
            throw new BusinessException(ApplicationConstants.ValidationCode.distribution_channel_exists_code);
        });
    }

    private void valid(DistributionChannelRequest request) {
        if (StringUtils.isEmpty(request.getType())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.distribution_channel_not_blank_type);
        }
        if (StringUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.distribution_channel_not_blank_code);
        }
        if (StringUtils.isEmpty(request.getName())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.distribution_channel_not_blank_name);
        }
    }

    @Transactional
    public DistributionChannel create(RequestContext context, DistributionChannelRequest request) {
        valid(request);
        checkExists(context, request);
        DistributionChannel distributionChannel = repo.save(DistributionChannel.of(context, request));
        sendMd(context, distributionChannel, ApplicationConstants.CMD_CREATE);
        return distributionChannel;
    }

    @Transactional
    public DistributionChannel update(RequestContext context, Long id, DistributionChannelRequest request) throws Exception {
        DistributionChannel distributionChannel = findById(context, id);
        valid(request);
        distributionChannel.updateFrom(context, request);
        DistributionChannel updatedDistributionChannel = repo.save(distributionChannel);
        sendMd(context, distributionChannel, ApplicationConstants.CMD_UPDATE);
        return updatedDistributionChannel;
    }

    @Transactional
    public DistributionChannel disable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_INACTIVE);
    }

    @Transactional
    public DistributionChannel changeStatus(RequestContext context, Long id, Integer status) {
        DistributionChannel distributionChannel = findById(context, id);
        distributionChannel.changeStatus(context, status);
        return repo.save(distributionChannel);
    }

    @Transactional
    public DistributionChannel enable(RequestContext context, Long id) {
        return changeStatus(context, id, ApplicationConstants.ENTITY_ACTIVE);
    }

    @Transactional(readOnly = true)
    public DistributionChannel findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(DistributionChannel.class, id));
    }

    @Transactional(readOnly = true)
    public List<BaseDistributionChannel> findByIds(RequestContext context, Set<Long> ids) {
        try (Stream<BaseDistributionChannel> stream = repo.findByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public Page<DistributionChannel> findByType(RequestContext context, String type, String keyword, Integer status, Pageable pageable) {
        return repo.findByCompanyId(context.getCompanyId(), keyword, status, type, pageable);
    }

    @Transactional(readOnly = true)
    public Page<DistributionChannel> getAll(RequestContext context, BasicSearch search, Pageable pageable) {
        return repo.findByCompanyId(context.getCompanyId(), search.getKeyword(), search.getStatus(), "#", pageable);
    }

    @Transactional(readOnly = true)
    public List<DistributionChannel> findByParentId(RequestContext context, Long parentId) {
        return repo.findByCompanyIdAndParentId(context.getCompanyId(), parentId);
    }

    @Transactional(readOnly = true)
    public List<DistributionChannel> findByType(RequestContext context, String type) {
        return repo.findByCompanyIdAndType(context.getCompanyId(), type);
    }

    private void sendMd(RequestContext context, DistributionChannel distributionChannel, String action) {
        try {
            EventRequest<Map<String, Object>> eventRequest = new EventRequest<>();
            Map<String, Object> payload = new HashMap<>();
            Map<String, Object> itemInfo = MapUtils.toMap(distributionChannel);
            payload.put("distribution_channel", itemInfo);
            payload.put("action", action);
            payload.put("entity", "distribution_channel");
            payload.put("uid", distributionChannel.getCreateBy() != null ? distributionChannel.getCreateBy() : "system");
            eventRequest.setPayload(payload);
            eventRequest.setCompanyId(context.getCompanyId());
            eventRequest.setEvent("sync-entity");
            StaticContextAccessor.getBean(EventPublish.class).publish("md-service", context.getCompanyId(), eventRequest);
            log.info("--------> eventRequest: {}", eventRequest);
        } catch (Exception ignored) {
            log.error("Error sending MD event for distribution channel: {}", distributionChannel.getId(), ignored);
        }
    }

    @Transactional
    public Map<String, Object> importList(RequestContext requestContext, boolean forceUpdate, String type, List<DistributionChannelRequest> distributionChannelRequests) throws Exception {
        List<DistributionChannel> distributionChannels = new ArrayList<>();
        Map<String, DistributionChannelRequest> groupByCode = distributionChannelRequests.stream().filter(item -> item.getCode() != null).collect(Collectors.toMap(DistributionChannelRequest::getCode, item -> item));
        Map<String, DistributionChannel> exitsList;
        try (Stream<DistributionChannel> stream = repo.getDistributionChannelByCodes(requestContext.getCompanyId(), type, groupByCode.keySet())) {
            exitsList = stream.collect(Collectors.toMap(DistributionChannel::getCode, dc -> dc));
        }
        Map<String, Object> errors = validate(requestContext, forceUpdate, distributionChannelRequests, exitsList);
        if (errors != null && !errors.isEmpty()) {
            return Map.of("errors", errors);
        }
        if (forceUpdate) {
            if (exitsList != null) {
                exitsList.forEach((code, distributionChannelExits) -> {
                    distributionChannelExits.updateFrom(requestContext, groupByCode.get(code));
                    distributionChannels.add(distributionChannelExits);
                    groupByCode.remove(distributionChannelExits.getCode());
                });
            }
        }
        distributionChannels.addAll(DistributionChannel.of(requestContext, type, groupByCode.values().stream().toList()));
        repo.saveAll(distributionChannels);
        // Publish events for each created/updated distribution channel
        distributionChannels.forEach(distributionChannel -> {
            sendMd(requestContext, distributionChannel, forceUpdate ? ApplicationConstants.CMD_UPDATE : ApplicationConstants.CMD_CREATE);
        });
        return Map.of();
    }

    public Map<String, Object> validate(RequestContext context, boolean forceUpdate, List<DistributionChannelRequest> requests, Map<String, DistributionChannel> groupByCode) {
        Map<String, Object> errors = new ConcurrentHashMap<>();
        requests.forEach(request -> {
            Map<String, Object> error = valid(context, forceUpdate, request, groupByCode.keySet());
            if (error != null) {
                errors.put(request.getId().toString(), error);
            }
        });
        return errors;
    }

    public Map<String, Object> valid(RequestContext context, boolean forceUpdate, DistributionChannelRequest request, Set<String> codeExist) {
        Map<String, Object> error = new ConcurrentHashMap<>();
        if (StringUtils.isEmpty(request.getCode())) {
            error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.distribution_channel_not_blank_code.getMsg()));
        } else {
            if (forceUpdate && codeExist.contains(request.getCode())) {
                error.put("code", MessageContext.getMessage(ApplicationConstants.ValidationCode.distribution_channel_exists_code.getMsg()));
            }
        }
        if (StringUtils.isEmpty(request.getName())) {
            error.put("name", MessageContext.getMessage(ApplicationConstants.ValidationCode.distribution_channel_not_blank_name.getMsg()));
        }

        if (!error.isEmpty()) {
            return error;
        }
        return null;
    }
}

