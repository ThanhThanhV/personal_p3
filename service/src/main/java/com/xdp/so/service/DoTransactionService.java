package com.xdp.so.service;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import com.xdp.so.dto.RequestContext;
import com.xdp.so.dto.request.DoTransactionRequest;
import com.xdp.so.dto.search.DoTransactionSearch;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ValidateUtils;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoTransactionService {

    final DoTransactionRepo repo;
    final SoHeaderRepo soHeaderRepo;
    final SoTransactionRepo soTransactionRepo;

    final SoHeaderService soHeaderService;
    final DoHeaderService doHeaderService;

    @Transactional(readOnly = true)
    public Page<DoTransaction> search(RequestContext context, DoTransactionSearch search, Pageable pageable) {
        return repo.search(
                context.getCompanyId(),
                search.getDoHeaderId(),
                search.getItemId(),
                search.getSiteId(),
                search.getWarehouseId(),
                search.getStatus(),
                pageable
        );
    }

    @Transactional
    public List<DoTransaction> processSave(RequestContext context, Long doHeaderId, DoTransactionRequest request) {
        DoHeader doHeader = doHeaderService.getById(context, doHeaderId);

        // Chi cho phep cap nhat khi trang thai la New
        if (!Objects.equals(doHeader.getStatus(), ApplicationConstants.STATUS_NEW)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.not_support_state);
        }

        Set<Long> deleteIds = request.getDeleteIds();
        List<DoTransactionDTO> DTOs = request.getTransactions();

        if (ObjectUtils.isEmpty(DTOs)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.request_required);
        }

        if (ObjectUtils.isNotEmpty(deleteIds) && !deleteIds.contains(-1L)) {
            repo.deleteByCompanyIdAndIdIn(context.getCompanyId(), deleteIds);
        }

        List<DoTransaction> processEntities = new ArrayList<>();
        Set<Long> soHeaderIds = new HashSet<>();
        Set<Long> soTransactionIds = new HashSet<>();

        // Lay ra tat ca SoHeaderId, SoTransactionId de validate
        DTOs.forEach(dto -> {
            Optional.ofNullable(dto.getSoHeaderId()).ifPresent(soHeaderIds::add);
            Optional.ofNullable(dto.getSoTransactionId()).ifPresent(soTransactionIds::add);
        });

        // Lay du lieu cu de cap nhap
        Map<Long, DoTransaction> existingByMap = repo.getDoTransactionBy(context.getCompanyId(), doHeader.getId(), deleteIds)
                .collect(Collectors.toMap(DoTransaction::getId, transaction -> transaction));

        // Lay du lieu SoHeader theo soHeaderIds
        Map<Long, SoHeader> soHeaderByMap = soHeaderRepo.findByCompanyIdAndIdIn(context.getCompanyId(), soHeaderIds)
                .collect(Collectors.toMap(SoHeader::getId, header -> header));

        // Lay du lieu SoTransaction theo soTransactionIds
        Map<Long, SoTransaction> soTransactionByMap = soTransactionRepo.findByCompanyIdAndIdIn(context.getCompanyId(), soTransactionIds)
                .collect(Collectors.toMap(SoTransaction::getId, transaction -> transaction));

        // Validate & Map du lieu moi (Item, Site, Warehouse)... tu ScmInvService... lam sau

        DTOs.forEach(dto -> {
            dto.setDoHeaderId(doHeader.getId());
            dto.setDoHeaderCode(doHeader.getCode());

            // Validate du lieu
            validate(dto);

            // Kiem tra SoTransaction co ton tai khong
            ValidateUtils.checkExists(soTransactionByMap, dto.getSoTransactionId(), ApplicationConstants.ValidationCode.so_transaction_not_found);

            // Kiem tra SoHeader co ton tai khong
            SoHeader soHeader = soHeaderByMap.get(dto.getSoHeaderId());
            if (ObjectUtils.isEmpty(soHeader)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.so_header_not_found);
            }

            if (ObjectUtils.isEmpty(dto.getId())) {
                dto.setSoHeaderId(soHeader.getId());
                dto.setSoHeaderCode(soHeader.getCode());
                processEntities.add(DoTransaction.create(context, dto));
            } else {
                DoTransaction existing = existingByMap.get(dto.getId());
                if (ObjectUtils.isEmpty(existing)) {
                    throw new BusinessException(ApplicationConstants.ValidationCode.not_found);
                }
                existing.update(context, dto);
                processEntities.add(existing);
            }
        });

        return repo.saveAll(processEntities);
    }

    @Transactional
    public DoTransaction create(RequestContext context, Long doHeaderId, DoTransactionDTO dto) {
        dto.setDoHeaderId(doHeaderId);
        validate(context, null, dto);
        DoTransaction entity = DoTransaction.create(context, dto);
        return repo.save(entity);
    }

    @Transactional
    public DoTransaction update(RequestContext context, Long id, DoTransactionDTO dto) {
        DoTransaction entity = getById(context, id);
        validate(context, entity, dto);
        entity.update(context, dto);
        return repo.save(entity);
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DoTransaction entity = getById(context, id);
        DoHeader doHeader = doHeaderService.getById(context, entity.getDoHeaderId());

        if (!Objects.equals(doHeader.getStatus(), ApplicationConstants.STATUS_NEW)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.not_support_state);
        }

        repo.delete(entity);
    }

    @Transactional(readOnly = true)
    public DoTransaction getById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoTransaction.class, id));
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByDoHeaderId(RequestContext context, Long doHeaderId) {
        return repo.getDoTransactionBy(context.getCompanyId(), doHeaderId, Set.of(-1L), Set.of(-1L), -1).toList();
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByDoHeaderCode(RequestContext context, String doHeaderCode) {
        return repo.getDoTransactionBy(context.getCompanyId(), doHeaderCode, -1).toList();
    }

    private void validate(RequestContext context, DoTransaction entity, DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getDoHeaderId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_do_header_id);
        } else {
            DoHeader doHeader = doHeaderService.getById(context, dto.getDoHeaderId());
            dto.setDoHeaderCode(doHeader.getCode());
        }

        if (ObjectUtils.isEmpty(dto.getSoHeaderId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_so_header_id);
        } else {
            SoHeader soHeader = soHeaderService.getById(context, dto.getSoHeaderId());
            dto.setSoHeaderCode(soHeader.getCode());
        }

        if (ObjectUtils.isEmpty(dto.getSoTransactionId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        if (ObjectUtils.isNotEmpty(entity)) {
            if (!Objects.equals(entity.getDoHeaderId(), dto.getDoHeaderId())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_change_do_header_id);
            }
            if (!Objects.equals(entity.getSoHeaderId(), dto.getSoHeaderId())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_change_so_header_id);
            }
            if (!Objects.equals(entity.getSoTransactionId(), dto.getSoTransactionId())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_change_so_transaction_id);
            }
        }

        validateBase(dto);
    }

    private void validate(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getDoHeaderId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_do_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getSoHeaderId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_so_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getSoTransactionId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        validateBase(dto);
    }

    private void validateBase(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_item_id);
        }
        if (ObjectUtils.isEmpty(dto.getSiteId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_site_id);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseId())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_warehouse_id);
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_unit);
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_blank_quantity);
        }
    }

}
