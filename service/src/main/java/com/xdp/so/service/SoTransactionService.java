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
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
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

    // final SoHeaderRepo soHeaderRepo;
    final SoTransactionRepo soTransactionRepo;
    // final DoTransactionRepo doTransactionRepo;

    final SoHeaderService soHeaderService;
    final SupportService supportService;

    final TransactionProcessor transactionProcessor;

    @Transactional(readOnly = true)
    public Page<SoTransactionDTO> search(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        return soTransactionRepo.search(
                context.getCompanyId(),
                search.getSoHeaderId(),
                search.getItemId(),
                search.getSiteId(),
                search.getWarehouseId(),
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
                search.getItemId(),
                search.getSiteId(),
                search.getWarehouseId(),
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

    public InfoResponse processSaveV2(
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
    public InfoResponse processSave(RequestContext context, Long soHeaderId, TransactionRequest<SoTransactionDTO> request) {
        InfoResponse response = InfoResponse.builder().error(false).build();

        boolean showError = request.isShowError();
        Map<Long, List<InfoMessageDTO>> infoMessages = new HashMap<>();

        SoHeader soHeader = soHeaderService.findById(context, soHeaderId);

        // Chi cho phep cap nhat khi trang thai la New
        if (!Objects.equals(soHeader.getStatus(), STATUS_NEW)) {
            throw new BusinessException(ValidationCode.not_support_state);
        }

        Set<Long> deleteIds = request.getDeleteIds();
        List<SoTransactionDTO> DTOs = request.getTransactions();

        if (ObjectUtils.isEmpty(DTOs) && ObjectUtils.isEmpty(deleteIds)) {
            throw new BusinessException(ValidationCode.request_required);
        }

        if (ObjectUtils.isNotEmpty(deleteIds) && !deleteIds.contains(-1L)) {
            soHeaderService.calculateTotalAmount(context, soHeader, deleteIds);
            soTransactionRepo.deleteByCompanyIdAndIdIn(context.getCompanyId(), deleteIds);
        }

        if (ObjectUtils.isEmpty(DTOs)) {
            return response;
        }

        List<SoTransaction> processEntities = new ArrayList<>();

        // Lay du lieu cu de cap nhap
        Map<Long, SoTransaction> existTransactionByMap = soTransactionRepo.getSoTransactionBy(context.getCompanyId(), soHeaderId, deleteIds)
                .collect(Collectors.toMap(SoTransaction::getId, poTransaction -> poTransaction));

        // Validate & Map du lieu moi (Item, Site, Warehouse)... tu ScmInvService... lam sau

        DTOs.forEach(dto -> {
            Long newId = SnowflakeId.getInstance().nextId();
            Long id = Optional.ofNullable(dto.getId()).orElse(newId);
            dto.setCheckId(id);
            if (id < 0) {
                dto.setId(newId);
            }

            // Validate du lieu
            validateConfirm(showError, infoMessages, id, dto);

            SoTransaction transaction = existTransactionByMap.get(id);
            if (ObjectUtils.isEmpty(transaction)) {
                dto.setCode(generateCode(context, soHeader));
                transaction = SoTransaction.create(context, soHeaderId, dto);
            } else {
                transaction.update(context, dto);
            }
            processEntities.add(transaction);

            // Cap nhap du lieu giao dich
            existTransactionByMap.put(transaction.getId(), transaction);
        });

        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
            return response;
        }

        // Xu ly tong tien
        processTotalAmount(existTransactionByMap.values().stream().toList(), soHeader);

        soTransactionRepo.saveAll(processEntities);

        return response;
    }*/

    @Transactional
    public SoTransaction create(RequestContext context, Long soHeaderId, SoTransactionDTO dto) {
        validate(null, dto);
        SoHeader soHeader = soHeaderService.findById(context, soHeaderId);
        SoTransaction entity = SoTransaction.create(context, soHeader, dto);
        return soTransactionRepo.save(entity);
    }

    @Transactional
    public SoTransaction update(RequestContext context, Long id, SoTransactionDTO dto) {
        SoTransaction entity = getById(context, id);
        validate(entity, dto);
        soHeaderService.getById(context, entity.getHeaderId());
        entity.update(context, dto);
        return soTransactionRepo.save(entity);
    }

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
    public List<SoTransactionDTO> getBySoHeaderId(RequestContext context, Long soHeaderId) {
        return soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), soHeaderId, Set.of(-1L), Set.of(-1L), -1).toList();
    }

    @Transactional(readOnly = true)
    public List<SoTransactionDTO> getBySoHeaderCode(RequestContext context, String headerCode) {
        return soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), headerCode, -1).toList();
    }

    /*@Transactional
    public void restoreData(RequestContext context, Set<Long> doTransactionIds) {
        Map<Long, Double> soTransactionByMap = doTransactionRepo
                .findByCompanyIdAndIdIn(context.getCompanyId(), doTransactionIds)
                .collect(Collectors.toMap(
                        DoTransaction::getRefId,
                        DoTransaction::getQuantity,
                        Double::sum
                ));

        if (ObjectUtils.isEmpty(soTransactionByMap)) {
            return;
        }

        List<SoTransaction> soTransactions = soTransactionRepo
                .findByCompanyIdAndIdIn(context.getCompanyId(), soTransactionByMap.keySet())
                .peek(transaction -> {
                    Double restoreQuantity = soTransactionByMap.getOrDefault(transaction.getId(), 0.0);
                    Double oldQuantityDelivered = Optional.ofNullable(transaction.getQuantityDelivered()).orElse(0.0);
                    transaction.setQuantityDelivered(oldQuantityDelivered - restoreQuantity);
                    transaction.setModifiedDate(new Date());
                    transaction.setUpdateBy(context.getRequester());
                })
                .collect(Collectors.toList());

        soTransactionRepo.saveAll(soTransactions);
    }*/

    /*@Transactional
    public void updateTransactionDeliveredQuantity(RequestContext context, DoTransactionDTO dto) {
        updateTransactionDeliveredQuantityInternal(
                context,
                dto.getId(),
                dto.getRefId(),
                dto.getQuantity(),
                true // Cong them (Khi thuc hien them moi hoac cap nhat)
        );
    }*/

    /*@Transactional
    public void updateTransactionDeliveredQuantity(RequestContext context, DoTransaction entity) {
        updateTransactionDeliveredQuantityInternal(
                context,
                entity.getId(),
                entity.getRefId(),
                entity.getQuantity(),
                false // Khong cong them (Khi thuc hien xoa)
        );
    }*/

    /*private void updateTransactionDeliveredQuantityInternal(
            RequestContext context,
            Long id,
            Long soTransactionId,
            Double quantity,
            boolean includeCurrent
    ) {
        Long ignoreId = Optional.ofNullable(id).orElse(-1L);

        Double currentQuantity = doTransactionRepo.sumQuantityDeliveredBySoTransactionId(
                context.getCompanyId(), ignoreId, soTransactionId
        );
        double totalDelivered = (currentQuantity == null ? 0D : currentQuantity);
        if (includeCurrent) {
            totalDelivered += (quantity == null ? 0D : quantity);
        }

        SoTransaction entity = soTransactionRepo.findByCompanyIdAndId(context.getCompanyId(), soTransactionId)
                .orElseThrow(() -> new EntityNotFoundException(SoTransaction.class, soTransactionId));
        entity.setQuantityDelivered(totalDelivered);

        if (entity.getQuantity() < entity.getQuantityDelivered()) {
            throw new BusinessException(ValidationCode.so_transaction_check_exceed_delivered_quantity);
        }

        soTransactionRepo.save(entity);
    }*/

    /*public void processTotalAmount(List<SoTransaction> transactions, SoHeader header) {
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (SoTransaction transaction : transactions) {
            if (ObjectUtils.isNotEmpty(transaction.getTotalAmount())) {
                totalAmount = totalAmount.add(transaction.getTotalAmount());
            }
        }
        header.setTotalAmount(totalAmount);

        soHeaderRepo.save(header);
    }*/

    private void validateConfirm(
            boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages,
            Long id, SoTransactionDTO dto
    ) {
        if (ObjectUtils.isEmpty(dto.getItemId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "item",
                    ValidationCode.so_transaction_not_blank_item_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getSiteId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "site",
                    ValidationCode.so_transaction_not_blank_site_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "warehouse",
                    ValidationCode.so_transaction_not_blank_warehouse_id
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
    }

    private void validate(SoTransaction entity, SoTransactionDTO dto) {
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
    }

    private void validate(SoTransactionDTO dto) {
        validateBase(dto);
    }

    private void validateBase(SoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemId())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_item_id);
        }
        if (ObjectUtils.isEmpty(dto.getSiteId())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_site_id);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseId())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_warehouse_id);
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_unit);
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            throw new BusinessException(ValidationCode.so_transaction_not_blank_quantity);
        }
    }

    public String generateCode(RequestContext context, SoHeader header) {
        return supportService.generateCode(
                context,
                ApplicationConstants.EntityType.so_transaction,
                Map.of(ApplicationConstants.GenCodeType.PO_HEADER.getValue(), header.getCode())
        );
    }

}
