package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.DoHeaderDTO;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.dto.search.DoHeaderSearch;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.WorkflowConfig;
import com.xdp.so.repository.DoHeaderRepo;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.service.base.IBaseHeaderService;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.workflow.sdk.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoHeaderService implements IBaseHeaderService<DoHeaderDTO, DoHeaderSearch> {

    final DoHeaderRepo doHeaderRepo;
    final DoTransactionRepo doTransactionRepo;

    final SupportService supportService;
    final WorkflowConfigService workflowConfigService;
    final WorkflowService<DoHeader> workflowService;

    @Override
    @Transactional(readOnly = true)
    public List<DoHeaderDTO> getList(RequestContext context, DoHeaderSearch search) {
        return doHeaderRepo.getList(context.getCompanyId(), search.getKeyword(), search.getStatus()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DoHeaderDTO getById(RequestContext context, Long id) {
        return doHeaderRepo.getById(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoHeaderDTO.class, id));
    }

    @Override
    @Transactional(readOnly = true)
    public DoHeaderDTO getByCode(RequestContext context, String code) {
        return doHeaderRepo.getByCode(context.getCompanyId(), code)
                .orElseThrow(() -> new EntityNotFoundException(DoHeaderDTO.class, code));
    }

    @Transactional(readOnly = true)
    public Page<DoHeader> search(RequestContext context, DoHeaderSearch search, Pageable pageable) {
        DoHeaderSearch.setDefaultData(search);
        return doHeaderRepo.search(
                context.getCompanyId(),
                search.getKeyword(),
                search.getTransCodes(),
                search.getCustomerCodes(),
                search.getFromDate(),
                search.getToDate(),
                search.getFromDocumentDate(),
                search.getToDocumentDate(),
                search.getFromTotalAmount(),
                search.getToTotalAmount(),
                search.getStatuses(),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<DoHeader> searchForRef(
            RequestContext context, String keyword, Long siteId,
            boolean remainingStock, Pageable pageable
    ) {
        keyword = Optional.ofNullable(keyword).orElse("#");
        siteId = Optional.ofNullable(siteId).orElse(-1L);

        return doHeaderRepo.searchForRef(
                context.getCompanyId(),
                keyword,
                siteId,
                remainingStock,
                pageable
        );
    }

    @Transactional
    public DoHeader create(RequestContext context, DoHeaderDTO dto) {
        dto.setCode(generateCode(context, dto));
        validate(dto);
        DoHeader entity = DoHeader.create(context, dto);
        return doHeaderRepo.save(entity);
    }

    @Transactional
    public DoHeader update(RequestContext context, Long id, DoHeaderDTO dto) {
        DoHeader entity = findById(context, id);
        validate(dto, entity);
        entity.update(context, dto);
        return doHeaderRepo.save(entity);
    }

    @Transactional
    public DoHeader changeStatus(RequestContext context, Long id, Integer status) {
        DoHeader entity = findById(context, id);
        entity.changeStatus(context, status);
        return doHeaderRepo.save(entity);
    }

    @Transactional(readOnly = true)
    public DoHeader findById(RequestContext context, Long id) {
        return doHeaderRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, id));
    }

    @Transactional(readOnly = true)
    public Stream<DoHeader> getByIds(RequestContext context, Set<Long> ids) {
        return doHeaderRepo.findByCompanyIdAndIdIn(context.getCompanyId(), ids);
    }

    /*@Transactional
    public void calculateTotalAmount(RequestContext context, DoHeader header, Set<Long> ignoreTransactionIds) {
        if (ObjectUtils.isEmpty(header)) {
            return;
        }

        Object[] result = doTransactionRepo.getTotalAndDiscount(context.getCompanyId(), header.getCode(), ignoreTransactionIds);
        BigDecimal totalAmount = (BigDecimal) result[0];

        header.setTotalAmount(totalAmount);

        doHeaderRepo.save(header);
    }*/

    @Transactional
    public DoHeader startRequest(RequestContext context, Long id) {
        DoHeader entity = doHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, id));

        Set<Integer> statusAllows = Set.of(
                ApplicationConstants.STATUS_NEW,
                ApplicationConstants.STATUS_RE_OPEN
        );
        if (!statusAllows.contains(entity.getStatus())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.not_change_record);
        }

        boolean exists = doTransactionRepo.existsByCompanyIdAndDoHeaderId(context.getCompanyId(), id);
        if (!exists) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_transaction);
        }

        String entityName = Pattern
                .compile("(?=\\p{Upper})")
                .splitAsStream(DoHeader.class.getSimpleName())
                .map(String::toLowerCase)
                .collect(Collectors.joining("_"));

        WorkflowConfig workflowConfig = workflowConfigService.findByEntityAndType(context, entityName, null);

        log.info("---> DoHeaderService.sendRequest() ---> workflowCode: {}, entityName: {}",
                workflowConfig.getWorkflowCode(), entityName);

        DoHeader result = workflowService.startRequest(
                entity, context.getCompanyId(), context.getRequester(), entityName, null,
                workflowConfig.getWorkflowCode(), entity.getName(), context.getLocale()
        );

        result.setStatus(ApplicationConstants.STATUS_PENDING);
        doHeaderRepo.save(result);

        return result;
    }

    @Transactional
    public DoHeader cancelRequest(RequestContext context, WorkflowRequest request) {
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);

        DoHeader rootEntity = doHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), rootId)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, rootId));

        if (Objects.equals(rootEntity.getStatus(), ApplicationConstants.STATUS_NEW)) {
            rootEntity.setStatus(ApplicationConstants.STATUS_CANCELLED);
            doHeaderRepo.save(rootEntity);
            return rootEntity;
        }

        DoHeader result = workflowService.cancelRequest(rootEntity, context.getCompanyId(), context.getRequester());
        result.setStatus(ApplicationConstants.STATUS_CANCELLED);
        doHeaderRepo.save(result);

        return result;
    }

    @Transactional
    public void finishRequest(RequestContext context, Integer status, WorkflowRequest request) {
        String state = Optional.ofNullable(request.getState()).orElse(StringUtils.EMPTY);
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);
        Long processInstanceId = Optional.ofNullable(request.getProcessInstanceId()).orElse(0L);

        if (Objects.equals(rootId, 0L) && Objects.equals(processInstanceId, 0L)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.request_invalid);
        }

        DoHeader rootEntity = doHeaderRepo
                .findByCompanyIdAndIdOrProcessInstanceId(context.getCompanyId(), rootId, processInstanceId)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, rootId));

        rootEntity.setStatus(status);
        if (ObjectUtils.isEmpty(state)) {
            rootEntity.setState(state);
        }

        doHeaderRepo.save(rootEntity);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getByProcessInstanceId(RequestContext context, Long processId) {
        DoHeader entity = doHeaderRepo
                .findByCompanyIdAndIdOrProcessInstanceId(context.getCompanyId(), 0L, processId)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, processId));

        Map<String, Object> result = new HashMap<>();
        result.put("id", entity.getId());

        return result;
    }

    private void validate(DoHeaderDTO dto) {
        validateRequired(dto.getTransCode(), dto.getTransDate(), dto.getPeriod(), dto.getCurrency(), dto.getExchangeRate());
    }

    private void validate(DoHeaderDTO dto, DoHeader entity) {
        validateRequired(dto.getTransCode(), dto.getTransDate(), dto.getPeriod(), dto.getCurrency(), dto.getExchangeRate());

        if (ObjectUtils.isNotEmpty(entity)) {
            if (!Objects.equals(dto.getCode(), entity.getCode())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_change_code);
            }
        }
    }

    private void validateRequired(Object transCode, Object transDate, Object period, Object currency, Object exchangeRate) {
        if (ObjectUtils.isEmpty(transCode)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_trans_code);
        }
        if (ObjectUtils.isEmpty(transDate)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_trans_date);
        }
        if (ObjectUtils.isEmpty(period)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_period);
        }
        if (ObjectUtils.isEmpty(currency)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_currency);
        }
        if (ObjectUtils.isEmpty(exchangeRate)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_exchange_rate);
        }
    }

    public String generateCode(RequestContext context, DoHeaderDTO dto) {
        return supportService.generateCode(context, ApplicationConstants.EntityType.do_header);
    }

}
