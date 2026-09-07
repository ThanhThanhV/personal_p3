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
import com.xdp.so.service.support.EntityReferenceResolver;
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

import java.util.*;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.STATUS_NEW;
import static com.xdp.so.utils.ApplicationConstants.ValidationCode;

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

    final EntityReferenceResolver entityReferenceResolver;

    @Transactional(readOnly = true)
    public Page<SoTransactionDTO> search(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        Long siteId = entityReferenceResolver.resolveSiteId(context, search.getSiteId(), search.getSiteCode());
        Long warehouseId = entityReferenceResolver.resolveWarehouseId(context, search.getWarehouseId(), search.getWarehouseCode());

        Page<SoTransactionDTO> page = soTransactionRepo.search(
                context.getCompanyId(),
                search.getSoHeaderId(),
                siteId,
                warehouseId,
                search.getStatus(),
                pageable
        );
        entityReferenceResolver.fillCodesAndNames(context, page.getContent());
        return page;
    }

    @Transactional(readOnly = true)
    public Page<SoTransactionDTO> searchForDO(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        Long itemId = entityReferenceResolver.resolveItemId(context, search.getItemId(), search.getItemCode());
        Long siteId = entityReferenceResolver.resolveSiteId(context, search.getSiteId(), search.getSiteCode());
        Long warehouseId = entityReferenceResolver.resolveWarehouseId(context, search.getWarehouseId(), search.getWarehouseCode());

        Page<SoTransactionProjection> page = soTransactionRepo.searchForDO(
                context.getCompanyId(),
                search.getSoHeaderId(),
                itemId,
                siteId,
                warehouseId,
                search.isRemainingStock(),
                search.getStatus(),
                pageable
        );

        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        List<SoTransactionDTO> list = page.getContent()
                .stream()
                .map(SoTransactionDTO::toDTO)
                .toList();

        entityReferenceResolver.fillCodesAndNames(context, list);

        return new PageImpl<>(list, pageable, page.getTotalElements());
    }

    /**
     * scm-po-service gọi qua SDK để tìm dòng SO theo item cho field "Đơn bán hàng" (popup Thông tin
     * bổ sung). Tìm cross toàn bộ SO header đã duyệt, khác {@link #searchForDO} vốn chỉ tìm trong 1
     * header. KHÔNG phân trang — đây là truy vấn "lấy toàn bộ candidate cho dropdown", trả thẳng List.
     */
    @Transactional(readOnly = true)
    public List<SoTransactionDTO> searchForRefPO(RequestContext context, SoTransactionSearch search) {
        Long itemId = entityReferenceResolver.resolveItemId(context, search.getItemId(), search.getItemCode());

        List<SoTransactionProjection> rows = soTransactionRepo.searchForRefPO(
                context.getCompanyId(),
                itemId,
                ApplicationConstants.STATUS_APPROVED,
                search.isRemainingStock(),
                search.getStatus()
        );

        if (rows.isEmpty()) {
            return List.of();
        }

        List<SoTransactionDTO> list = rows.stream()
                .map(SoTransactionDTO::toDTO)
                .toList();

        entityReferenceResolver.fillCodesAndNames(context, list);

        return list;
    }

    public InfoResponse processSave(
            RequestContext context, Long headerId,
            TransactionRequest<SoTransactionDTO> request
    ) {
        SoHeaderDTO soHeaderDTO = soHeaderService.getById(context, headerId);

        if (!Objects.equals(soHeaderDTO.getStatus(), STATUS_NEW)) {
            return InfoResponse.builder().error(false).build();
        }

        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(context, BusinessType.SO.getValue(), soHeaderDTO, request);

        InfoResponse response = InfoResponse.builder().build();
        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
        }

        return response;
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        SoTransaction entity = getById(context, id);
        SoHeader soHeader = soHeaderService.findById(context, entity.getHeaderId());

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
        List<SoTransactionDTO> transactions;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), soHeaderId, Set.of(-1L), Set.of(-1L), -1)) {
            transactions = stream.toList();
        }
        entityReferenceResolver.fillCodesAndNames(context, transactions);
        return withExtraFields(context, transactions);
    }

    @Transactional(readOnly = true)
    public List<SoTransactionDTO> getByHeaderCode(RequestContext context, String headerCode) {
        List<SoTransactionDTO> transactions;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), headerCode, -1)) {
            transactions = stream.toList();
        }
        entityReferenceResolver.fillCodesAndNames(context, transactions);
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

    private void validate(SoTransactionDTO dto) {
        validateBase(dto);
    }

    private void validateBase(SoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemCode()) && dto.getItemId() == null) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_item_code);
        }
        if (ObjectUtils.isEmpty(dto.getSiteCode()) && dto.getSiteId() == null) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_site_code);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseCode()) && dto.getWarehouseId() == null) {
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
