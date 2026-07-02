package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.projection.SoTransactionProjection;
import com.xdp.so.dto.search.SoTransactionSearch;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.factory.SoTypeExtensionFactory;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.BusinessType;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.xdp.so.utils.ApplicationConstants.STATUS_NEW;
import static com.xdp.so.utils.ApplicationConstants.ValidationCode;
import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SoTransactionService {

    final SoTransactionRepo soTransactionRepo;

    final SoHeaderService soHeaderService;
    final SupportService supportService;

    final TransactionProcessor transactionProcessor;
    final SoTransactionExtensionFactory soTransactionExtensionFactory;

    final SoTypeExtensionFactory soTypeExtFactory;

    @Transactional(readOnly = true)
    public Page<SoTransactionDTO> search(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        return soTransactionRepo.search(
                context.getCompanyId(),
                search.getSoHeaderId(),
                search.getSiteCode(),
                search.getWarehouseCode(),
                // search.isRemainingStock(),
                search.getStatus(),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<SoTransactionDTO> searchForDO(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        Page<SoTransactionProjection> page = soTransactionRepo.searchForDO(
                context.getCompanyId(),
                search.getSoHeaderId(),
                search.getItemCode(),
                search.getSiteCode(),
                search.getWarehouseCode(),
                search.isRemainingStock(),
                search.getStatus(),
                pageable
        );

        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        // Convert projection → DTO
        List<SoTransactionDTO> list = page.getContent()
                .stream()
                .map(SoTransactionDTO::toDTO)
                .toList();

        return new PageImpl<>(list, pageable, page.getTotalElements());
    }

    public InfoResponse processSave(
            RequestContext context, Long headerId,
            TransactionRequest<SoTransactionDTO> request
    ) {
        SoHeaderDTO soHeaderDTO = soHeaderService.getById(context, headerId);

        // Chi xoa duoc khi SO Header o trang thai MOI
        if (!Objects.equals(soHeaderDTO.getStatus(), STATUS_NEW)) {
            return InfoResponse.builder().error(false).build();
        }

        // Xu ly luu du lieu
        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(context, BusinessType.SO.getValue(), soHeaderDTO, request);

        InfoResponse response = InfoResponse.builder().build();
        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
        }

        return response;
    }

    /*@Transactional
    public SoTransaction create(RequestContext context, Long soHeaderId, SoTransactionDTO dto) {
        validate(null, dto);
        SoHeader soHeader = soHeaderService.findById(context, soHeaderId);
        SoTransaction entity = SoTransaction.create(context, soHeader, dto);
        return soTransactionRepo.save(entity);
    }*/

    /*@Transactional
    public SoTransaction update(RequestContext context, Long id, SoTransactionDTO dto) {
        SoTransaction entity = getById(context, id);
        validate(entity, dto);
        soHeaderService.getById(context, entity.getHeaderId());
        entity.update(context, dto);
        return soTransactionRepo.save(entity);
    }*/

    @Transactional
    public void delete(RequestContext context, Long id) {
        SoTransaction entity = getById(context, id);
        SoHeader soHeader = soHeaderService.findById(context, entity.getHeaderId());

        // Chi cho phep cap nhat khi trang thai la New
        if (!Objects.equals(soHeader.getStatus(), STATUS_NEW)) {
            throw new BusinessException(ValidationCode.not_support_state);
        }

        soTransactionRepo.delete(entity);
    }

    @Transactional(readOnly = true)
    public SoTransaction getById(RequestContext context, Long id) {
        return soTransactionRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(SoTransaction.class, id));
    }

    @Transactional(readOnly = true)
    public List<SoTransactionDTO> getByHeaderId(RequestContext context, Long soHeaderId) {
        List<SoTransactionDTO> transactions = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), soHeaderId, Set.of(-1L), Set.of(-1L), -1).toList();
        return withExtraFields(context, transactions);
    }

    @Transactional(readOnly = true)
    public List<SoTransactionDTO> getByHeaderCode(RequestContext context, String headerCode) {
        List<SoTransactionDTO> transactions = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), headerCode, -1).toList();
        return withExtraFields(context, transactions);
    }

    private List<SoTransactionDTO> withExtraFields(RequestContext context, List<SoTransactionDTO> transactions) {
        if (ObjectUtils.isEmpty(transactions)) {
            return transactions;
        }
        ISoTransactionExtension ext = soTransactionExtensionFactory.get(context.getCompanyId());
        Set<Long> ids = transactions.stream().map(SoTransactionDTO::getId).collect(java.util.stream.Collectors.toSet());
        Map<Long, Map<String, Object>> extraFieldsByTransactionId = ext.loadExtraFields(context, ids);
        transactions.forEach(dto -> {
            Map<String, Object> extra = extraFieldsByTransactionId.get(dto.getId());
            if (extra != null) {
                dto.getExtData().putAll(extra);
            }
        });
        return transactions;
    }

    /*private void validateConfirm(
            boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages,
            Long id, SoTransactionDTO dto
    ) {
        if (ObjectUtils.isEmpty(dto.getItemCode())) {
            handleInfoMessages(
                    showError, infoMessages, id, "item",
                    ValidationCode.so_transaction_not_blank_item_code
            );
        }
        if (ObjectUtils.isEmpty(dto.getSiteCode())) {
            handleInfoMessages(
                    showError, infoMessages, id, "site",
                    ValidationCode.so_transaction_not_blank_site_code
            );
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseCode())) {
            handleInfoMessages(
                    showError, infoMessages, id, "warehouse",
                    ValidationCode.so_transaction_not_blank_warehouse_code
            );
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            handleInfoMessages(
                    showError, infoMessages, id, "unit",
                    ValidationCode.so_transaction_not_blank_unit
            );
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            handleInfoMessages(
                    showError, infoMessages, id, "quantity",
                    ValidationCode.so_transaction_not_blank_quantity
            );
        }
    }*/

    /*private void validate(SoTransaction entity, SoTransactionDTO dto) {
        if (ObjectUtils.isNotEmpty(entity)) {
            if (!Objects.equals(entity.getHeaderId(), dto.getHeaderId())) {
                throw new BusinessException(ValidationCode.so_transaction_not_change_so_header_id);
            }
            if (!Objects.equals(entity.getCode(), dto.getCode())) {
                throw new BusinessException(ValidationCode.so_transaction_not_change_code);
            }
            // ...
        }
        validateBase(dto);
    }*/

    private void validate(SoTransactionDTO dto) {
        validateBase(dto);
    }

    private void validateBase(SoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemCode())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_item_code);
        }
        if (ObjectUtils.isEmpty(dto.getSiteCode())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_site_code);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseCode())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_warehouse_code);
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_unit);
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_quantity);
        }
    }

    public String generateCode(RequestContext context, SoHeader header) {
        return supportService.generateCode(context, ApplicationConstants.EntityType.so_transaction, Map.of(ApplicationConstants.GenCodeType.PO_HEADER.getValue(), header.getCode()));
    }

}
