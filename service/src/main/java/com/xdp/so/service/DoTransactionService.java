package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_inv.sdk.api.SharedItemAPI;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.request.IDTypeRequest;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import com.xdp.so.dto.request.BaseTransactionRequest;
import com.xdp.so.dto.search.DoTransactionSearch;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoHeaderRepo;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.*;
import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoTransactionService {

    final DoHeaderRepo doHeaderRepo;
    final DoTransactionRepo doTransactionRepo;
    final SoHeaderRepo soHeaderRepo;
    final SoTransactionRepo soTransactionRepo;

    final SoHeaderService soHeaderService;
    final SoTransactionService soTransactionService;
    final DoHeaderService doHeaderService;

    final SharedItemAPI sharedItemAPI;
    final SharedItemWarehouseAPI sharedItemWarehouseAPI;

    @Transactional(readOnly = true)
    public Page<DoTransactionDTO> search(RequestContext context, DoTransactionSearch search, Pageable pageable) {
        Page<DoTransactionDTO> page = doTransactionRepo.search(
                context.getCompanyId(),
                search.getDoHeaderId(),
                search.getItemId(),
                search.getSiteId(),
                search.getWarehouseId(),
                search.isRemainingStock(),
                search.getStatus(),
                pageable
        );

        List<DoTransactionDTO> list = page.stream().toList();

        if (ObjectUtils.isEmpty(list)) {
            return new PageImpl<>(list, pageable, 0);
        }

        processBindData(context, list, false);

        return new PageImpl<>(list, pageable, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getListByForInv(RequestContext context, SiteRequest siteRequest) {
        if (ObjectUtils.isEmpty(siteRequest)) {
            throw new BusinessException(ValidationCode.request_required);
        }

        Set<Long> headerIds = new HashSet<>();
        Set<Long> transactionIds = new HashSet<>();

        Long siteId = siteRequest.getSiteId();
        List<IDTypeRequest> requests = siteRequest.getRequests();

        requests.forEach(request -> {
            if (ObjectUtils.isEmpty(request.getId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_id);
            }
            if (ObjectUtils.isEmpty(request.getType())) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_type);
            }

            if ("HEADER".equalsIgnoreCase(request.getType())) {
                headerIds.add(request.getId());
            } else if ("TRANSACTION".equalsIgnoreCase(request.getType())) {
                transactionIds.add(request.getId());
            }
        });

        if (headerIds.equals(Set.of(-1L)) && transactionIds.equals(Set.of(-1L))) {
            return Collections.emptyList();
        }

        List<DoTransactionDTO> result = new ArrayList<>(doTransactionRepo
                .getListDataByHeaderIds(context.getCompanyId(), siteId, headerIds)
                .toList());

        Set<Long> existingIds = result.stream()
                .map(DoTransactionDTO::getId)
                .collect(Collectors.toSet());

        if (ObjectUtils.isNotEmpty(existingIds) && ObjectUtils.isNotEmpty(transactionIds)) {
            // Lay cac transactionIds con thieu
            Set<Long> missingIds = transactionIds.stream()
                    .filter(id -> !existingIds.contains(id))
                    .collect(Collectors.toSet());

            List<DoTransactionDTO> missingDTOs = missingIds.isEmpty()
                    ? List.of()
                    : doTransactionRepo.getListDataByTransactionIds(context.getCompanyId(), siteId, missingIds).toList();

            result.addAll(missingDTOs);
        } else {
            List<DoTransactionDTO> filterDTOs = (ObjectUtils.isEmpty(transactionIds))
                    ? List.of()
                    : doTransactionRepo.getListDataByTransactionIds(context.getCompanyId(), siteId, transactionIds).toList();

            result.addAll(filterDTOs);
        }

        processBindData(context, result, true);

        return result;
    }

    @Transactional
    public InfoResponse processSave(RequestContext context, Long doHeaderId, TransactionRequest<DoTransactionDTO> request) {
        Long cid = context.getCompanyId();

        InfoResponse response = InfoResponse.builder().error(false).build();

        boolean showError = request.isShowError();
        Map<Long, List<InfoMessageDTO>> infoMessages = new HashMap<>();

        DoHeader doHeader = doHeaderService.getById(context, doHeaderId);

        // Chi cho phep cap nhat khi trang thai la New
        if (!Objects.equals(doHeader.getStatus(), STATUS_NEW)) {
            throw new BusinessException(ValidationCode.not_support_state);
        }

        Set<Long> deleteIds = request.getDeleteIds();
        List<DoTransactionDTO> DTOs = request.getTransactions();

        if (ObjectUtils.isEmpty(DTOs) && ObjectUtils.isEmpty(deleteIds)) {
            throw new BusinessException(ValidationCode.request_required);
        }

        if (ObjectUtils.isNotEmpty(deleteIds) && !deleteIds.contains(-1L)) {
            soTransactionService.restoreData(context, deleteIds);
            doTransactionRepo.deleteByCompanyIdAndIdIn(context.getCompanyId(), deleteIds);
        }

        if (ObjectUtils.isEmpty(DTOs)) {
            return response;
        }

        List<DoTransactionDTO> processDTOs = new ArrayList<>();
        List<DoTransaction> processEntities = new ArrayList<>();
        List<SoTransaction> soTransactions = new ArrayList<>();
        Set<Long> findSoHeaderIds = new HashSet<>();
        Set<Long> soHeaderIds = new HashSet<>();
        Set<Long> soTransactionIds = new HashSet<>();

        // Lay ra tat ca SoHeaderId, SoTransactionId de validate
        DTOs.forEach(dto -> {
            Optional.ofNullable(dto.getSoHeaderId()).ifPresent(soHeaderIds::add);

            if ("HEADER".equalsIgnoreCase(dto.getType())) {
                findSoHeaderIds.add(dto.getSoHeaderId());
            } else {
                Optional.ofNullable(dto.getSoTransactionId()).ifPresent(soTransactionIds::add);
                processDTOs.add(dto);
            }
        });

        // Lay danh sach PoTransactionDTO tu nhieu phieu findSoHeaderIds va ignore soTransactionIds
        soTransactionRepo.getSoTransactionDTOsBy(cid, findSoHeaderIds, soTransactionIds, ENTITY_ACTIVE)
                .forEach(dto -> {
                    Optional.ofNullable(dto.getId()).ifPresent(soTransactionIds::add);
                    DoTransactionDTO doTransactionDTO = DoTransaction.create(context, dto);
                    processDTOs.add(doTransactionDTO);
                });

        // Lay du lieu cu de cap nhap
        Map<String, DoTransaction> existTransactionByMap = new HashMap<>();
        doTransactionRepo.getDoTransactionBy(cid, doHeaderId, deleteIds)
                .forEach(dto -> {
                    String key = StringUtils.buildMultiKey(dto.getSoHeaderId(), dto.getSoTransactionId());
                    existTransactionByMap.put(key, dto);
                });

        // Lay du lieu SoHeader theo soHeaderIds
        Map<Long, SoHeader> soHeaderByMap = soHeaderRepo.findByCompanyIdAndIdIn(context.getCompanyId(), soHeaderIds)
                .collect(Collectors.toMap(SoHeader::getId, header -> header));

        // Lay du lieu SoTransaction theo soTransactionIds
        Map<Long, SoTransaction> soTransactionByMap = soTransactionRepo.findByCompanyIdAndIdIn(context.getCompanyId(), soTransactionIds)
                .collect(Collectors.toMap(SoTransaction::getId, transaction -> transaction));

        // Lay du lieu DoTransaction theo SoTransactionId de tinh so luong da xuat
        Map<Long, Double> currentQuantityDeliveredByMap = doTransactionRepo.sumQuantityDeliveredBySoTransactionIds(context.getCompanyId(), soTransactionIds)
                .stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> (Double) row[1]
                ));

        // Validate & Map du lieu moi (Item, Site, Warehouse)... tu ScmInvService... lam sau

        processDTOs.forEach(dto -> {
            Long id = dto.getId();

            // Kiem tra SoHeader co ton tai khong
            SoHeader soHeader = soHeaderByMap.get(dto.getSoHeaderId());
            if (ObjectUtils.isEmpty(soHeader)) {
                handleInfoMessages(
                        showError, infoMessages, id, "soHeader",
                        ValidationCode.so_header_not_found
                );
            }

            // Kiem tra SoTransaction co ton tai khong
            SoTransaction soTransaction = soTransactionByMap.get(dto.getSoTransactionId());
            if (ObjectUtils.isEmpty(soTransaction)) {
                handleInfoMessages(
                        showError, infoMessages, id, "soTransaction",
                        ValidationCode.so_transaction_not_found
                );
            }

            Double oldQuantityDelivered = 0.0D;

            String key = StringUtils.buildMultiKey(dto.getSoHeaderId(), dto.getSoTransactionId());
            DoTransaction transaction = existTransactionByMap.get(key);
            if (ObjectUtils.isEmpty(transaction)) {
                dto.setSoHeaderId(soHeader.getId());
                dto.setSoHeaderCode(soHeader.getCode());
                transaction = DoTransaction.create(context, doHeader, dto);

            } else {
                oldQuantityDelivered = transaction.getQuantity();
                transaction.update(context, dto);
            }

            processEntities.add(transaction);

            // Cap nhap du lieu giao dich
            existTransactionByMap.put(key, transaction);

            // Validate du lieu lai xem da dung chua
            validateConfirm(showError, infoMessages, id, dto);

            // Cap nhat lai so luong da xuat tren SoTransaction
            Double currentQuantityDelivered = currentQuantityDeliveredByMap.getOrDefault(dto.getSoTransactionId(), 0.0) - oldQuantityDelivered;
            Double quantityDelivered = Optional.ofNullable(dto.getQuantity()).orElse(0.0) + currentQuantityDelivered;
            soTransaction.setQuantityDelivered(quantityDelivered);
            if (soTransaction.getQuantity() - soTransaction.getQuantityDelivered() < 0) {
                handleInfoMessages(
                        showError, infoMessages, id, "quantity",
                        ValidationCode.so_transaction_check_exceed_delivered_quantity
                );
            }
            soTransactions.add(soTransaction);
        });

        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
            return response;
        }

        // Xu ly tong tien
        processTotalAmount(existTransactionByMap.values().stream().toList(), doHeader);

        // Luu du lieu SoTransaction da thuc hien cap nhat so luong xuat
        if (ObjectUtils.isNotEmpty(soTransactions)) {
            soTransactionRepo.saveAll(soTransactions);
        }

        doTransactionRepo.saveAll(processEntities);

        return response;
    }

    @Transactional
    public void updateQuantityInv(RequestContext context, Map<String, Double> updateByMap) {
        if (ObjectUtils.isEmpty(updateByMap)) {
            return;
        }

        Set<String> refCodes = updateByMap.keySet();

        List<DoTransaction> transactions = doTransactionRepo
                .findByCompanyIdAndCodeIn(context.getCompanyId(), refCodes)
                .peek(transaction -> {
                    Double updateQuantity = updateByMap.getOrDefault(transaction.getCode(), 0.0);
                    transaction.setInvQuantityReceived(updateQuantity);
                    transaction.setModifiedDate(new Date());
                    transaction.setUpdateBy(context.getRequester());
                })
                .collect(Collectors.toList());

        doTransactionRepo.saveAll(transactions);
    }

    @Transactional
    public DoTransaction create(RequestContext context, Long doHeaderId, DoTransactionDTO dto) {
        validate(context, null, dto);

        soTransactionService.updateTransactionDeliveredQuantity(context, dto);
        DoHeader doHeader = doHeaderService.getById(context, doHeaderId);
        SoHeader soHeader = soHeaderService.getById(context, dto.getSoHeaderId());

        dto.setSoHeaderCode(soHeader.getCode());
        DoTransaction entity = DoTransaction.create(context, doHeader, dto);
        return doTransactionRepo.save(entity);
    }

    @Transactional
    public DoTransaction update(RequestContext context, Long id, DoTransactionDTO dto) {
        DoTransaction entity = getById(context, id);
        validate(context, entity, dto);
        soTransactionService.updateTransactionDeliveredQuantity(context, dto);
        entity.update(context, dto);
        return doTransactionRepo.save(entity);
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DoTransaction entity = getById(context, id);
        DoHeader doHeader = doHeaderService.getById(context, entity.getDoHeaderId());

        if (!Objects.equals(doHeader.getStatus(), STATUS_NEW)) {
            throw new BusinessException(ValidationCode.not_support_state);
        }

        soTransactionService.updateTransactionDeliveredQuantity(context, entity);

        doTransactionRepo.delete(entity);
    }

    @Transactional(readOnly = true)
    public DoTransaction getById(RequestContext context, Long id) {
        return doTransactionRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoTransaction.class, id));
    }

    @Transactional(readOnly = true)
    public DoTransactionDTO getByCode(RequestContext context, String code) {
        return doTransactionRepo.getByCode(context.getCompanyId(), code)
                .orElseThrow(() -> new EntityNotFoundException(DoTransactionDTO.class, code));
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByCodes(RequestContext context, Set<String> codes) {
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByCodes(context.getCompanyId(), codes)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByDoHeaderId(RequestContext context, Long doHeaderId) {
        return doTransactionRepo.getDoTransactionDTOsBy(context.getCompanyId(), doHeaderId, Set.of(-1L), Set.of(-1L), -1).toList();
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByDoHeaderCode(RequestContext context, String doHeaderCode) {
        return doTransactionRepo.getDoTransactionDTOsBy(context.getCompanyId(), doHeaderCode, -1).toList();
    }

    public void processTotalAmount(List<DoTransaction> transactions, DoHeader header) {
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (DoTransaction transaction : transactions) {
            if (ObjectUtils.isNotEmpty(transaction.getTotalAmount())) {
                totalAmount = totalAmount.add(transaction.getTotalAmount());
            }
        }
        header.setTotalAmount(totalAmount);

        doHeaderRepo.save(header);
    }

    private void processBindData(RequestContext context, List<DoTransactionDTO> list, boolean hasRef) {
        if (ObjectUtils.isEmpty(list)) {
            return;
        }

        List<Long> itemIds = new ArrayList<>();
        List<InfoExchangeDTO> exchangeDTOs = new ArrayList<>();
        list.forEach(dto -> {
            if (hasRef) {
                dto.setRefCode(dto.getCode());
                dto.setRefId(dto.getId());
            }
            if (ObjectUtils.isNotEmpty(dto.getItemId())) {
                itemIds.add(dto.getItemId());
            }

            InfoExchangeDTO infoExchangeDTO = InfoExchangeDTO.builder()
                    .siteId(dto.getSiteId())
                    .warehouseId(dto.getWarehouseId())
                    .itemId(dto.getItemId())
                    .build();
            exchangeDTOs.add(infoExchangeDTO);
        });

        List<ItemDTO> itemDTOs = sharedItemAPI.getByIds(context.getCompanyId(), context.getRequester(), itemIds);
        Map<Long, ItemDTO> itemDTOByMap = ObjectUtils.isNotEmpty(itemDTOs)
                ? itemDTOs.stream().collect(Collectors.toMap(ItemDTO::getId, item -> item))
                : new HashMap<>();

        List<InfoExchangeDTO> infoExchangeDTOs = sharedItemWarehouseAPI.getInfoExchanges(context.getCompanyId(), context.getRequester(), exchangeDTOs);
        Map<String, List<InfoExchangeDTO>> infoExchangeDTOsByMap = ObjectUtils.isNotEmpty(infoExchangeDTOs)
                ? infoExchangeDTOs.stream().collect(Collectors.groupingBy(item -> StringUtils.buildMultiKey(item.getSiteId(), item.getWarehouseId(), item.getItemId())))
                : new HashMap<>();

        list.forEach(dto -> {
            ItemDTO itemDTO = itemDTOByMap.getOrDefault(dto.getItemId(), new ItemDTO());
            dto.setItemCode(itemDTO.getCode());
            dto.setItemName(itemDTO.getName());
            dto.setItemAccountId(itemDTO.getAccountId());

            String key = StringUtils.buildMultiKey(dto.getSiteId(), dto.getWarehouseId(), dto.getItemId());
            List<InfoExchangeDTO> infoExchanges = infoExchangeDTOsByMap.get(key);
            dto.setInfoExchanges(infoExchanges);
        });
    }

    private void validateConfirm(
            boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages,
            Long id, DoTransactionDTO dto
    ) {
        if (ObjectUtils.isEmpty(dto.getDoHeaderId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "doHeaderId",
                    ValidationCode.do_transaction_not_blank_do_header_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getSoHeaderId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "soHeaderId",
                    ValidationCode.do_transaction_not_blank_so_header_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getSoTransactionId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "soTransactionId",
                    ValidationCode.do_transaction_not_blank_so_transaction_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getItemId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "item",
                    ValidationCode.do_transaction_not_blank_item_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getSiteId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "site",
                    ValidationCode.do_transaction_not_blank_site_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "warehouse",
                    ValidationCode.do_transaction_not_blank_warehouse_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            handleInfoMessages(
                    showError, infoMessages, id, "unit",
                    ValidationCode.do_transaction_not_blank_unit
            );
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            handleInfoMessages(
                    showError, infoMessages, id, "quantity",
                    ValidationCode.do_transaction_not_blank_quantity
            );
        }
    }

    private void validate(RequestContext context, DoTransaction entity, DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getSoHeaderId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_header_id);
        } else {
            SoHeader soHeader = soHeaderService.getById(context, dto.getSoHeaderId());
            dto.setSoHeaderCode(soHeader.getCode());
        }

        if (ObjectUtils.isEmpty(dto.getSoTransactionId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        if (ObjectUtils.isNotEmpty(entity)) {
            if (ObjectUtils.isEmpty(dto.getDoHeaderId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_do_header_id);
            } else {
                DoHeader doHeader = doHeaderService.getById(context, dto.getDoHeaderId());
                dto.setDoHeaderCode(doHeader.getCode());
            }

            if (!Objects.equals(entity.getDoHeaderId(), dto.getDoHeaderId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_do_header_id);
            }
            if (!Objects.equals(entity.getSoHeaderId(), dto.getSoHeaderId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_so_header_id);
            }
            if (!Objects.equals(entity.getSoTransactionId(), dto.getSoTransactionId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_so_transaction_id);
            }
        }

        validateBase(dto);
    }

    private void validate(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getDoHeaderId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_do_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getSoHeaderId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getSoTransactionId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        validateBase(dto);
    }

    private void validateBase(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_item_id);
        }
        if (ObjectUtils.isEmpty(dto.getSiteId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_site_id);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_warehouse_id);
        }
        if (ObjectUtils.isEmpty(dto.getUnit())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_unit);
        }
        if (ObjectUtils.isEmpty(dto.getQuantity())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_quantity);
        }
    }

}
