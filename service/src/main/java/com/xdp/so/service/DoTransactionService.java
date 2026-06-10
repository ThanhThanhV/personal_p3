package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_inv.sdk.api.SharedInvTransactionAPI;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.QuantitySummaryDTO;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_inv.sdk.dto.response.InfoResponse;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.projection.DoTransactionProjection;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.dto.search.DoTransactionSearch;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.service.base.BaseTransactionService;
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

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.*;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoTransactionService extends BaseTransactionService<DoTransactionDTO> {

    final DoTransactionRepo doTransactionRepo;

    final SoHeaderService soHeaderService;
    final DoHeaderService doHeaderService;

    final TransactionProcessor transactionProcessor;

    final ItemClient itemClient;
    final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    final SharedInvTransactionAPI sharedInvTransactionAPI;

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

    public InfoResponse processSave(
            RequestContext context, Long headerId,
            TransactionRequest<DoTransactionDTO> request
    ) {
        DoHeaderDTO doHeaderDTO = doHeaderService.getById(context, headerId);

        // Chi xoa duoc khi DO Header o trang thai MOI
        if (!Objects.equals(doHeaderDTO.getStatus(), STATUS_NEW)) {
            return InfoResponse.builder().error(false).build();
        }

        // Xu ly luu du lieu
        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(context, BusinessType.DO.getValue(), doHeaderDTO, request);

        InfoResponse response = InfoResponse.builder().build();
        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
        }

        return response;
    }

    @Transactional
    public DoTransaction create(RequestContext context, Long doHeaderId, DoTransactionDTO dto) {
        validate(context, null, dto);

        DoHeader doHeader = doHeaderService.findById(context, doHeaderId);
        soHeaderService.getByCode(context, dto.getRefHeaderCode());

        DoTransaction entity = DoTransaction.create(context, doHeader, dto);
        return doTransactionRepo.save(entity);
    }

    @Transactional
    public DoTransaction update(RequestContext context, Long id, DoTransactionDTO dto) {
        DoTransaction entity = getById(context, id);
        validate(context, entity, dto);
        entity.update(context, dto);
        return doTransactionRepo.save(entity);
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DoTransaction entity = getById(context, id);
        DoHeader doHeader = doHeaderService.findById(context, entity.getHeaderId());

        if (!Objects.equals(doHeader.getStatus(), STATUS_NEW)) {
            throw new BusinessException(ValidationCode.not_support_state);
        }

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
    public List<DoTransactionDTO> getByIds(RequestContext context, Set<Long> ids) {
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionProjection> getByHeaderId(RequestContext context, Long headerId) {
        try (Stream<DoTransactionProjection> stream = doTransactionRepo.findByHeaderId(context.getCompanyId(), headerId)) {
            List<DoTransactionProjection> result = stream.toList();
            processBindDataProjection(context, result, false);
            return result;
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByHeaderCode(RequestContext context, String doHeaderCode) {
        return doTransactionRepo.getDoTransactionDTOsBy(context.getCompanyId(), doHeaderCode, -1).toList();
    }

    /*private void validateConfirm(
            boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages,
            Long id, DoTransactionDTO dto
    ) {
        if (ObjectUtils.isEmpty(dto.getHeaderId())) {
            handleInfoMessages(
                    showError, infoMessages, id, "doHeaderId",
                    ValidationCode.do_transaction_not_blank_do_header_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getRefHeaderCode())) {
            handleInfoMessages(
                    showError, infoMessages, id, "soHeaderId",
                    ValidationCode.do_transaction_not_blank_so_header_id
            );
        }
        if (ObjectUtils.isEmpty(dto.getRefId())) {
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
    }*/

    private void validate(RequestContext context, DoTransaction entity, DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getRefHeaderCode())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_header_id);
        } else {
            SoHeaderDTO soHeaderDTO = soHeaderService.getByCode(context, dto.getRefHeaderCode());
            entity.setRefHeaderCode(soHeaderDTO.getCode());
        }

        if (ObjectUtils.isEmpty(dto.getRefId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        if (ObjectUtils.isNotEmpty(entity)) {
            if (ObjectUtils.isEmpty(dto.getHeaderId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_do_header_id);
            } else {
                DoHeaderDTO headerDTO = doHeaderService.getById(context, dto.getHeaderId());
                entity.setHeaderId(headerDTO.getId());
                entity.setHeaderCode(headerDTO.getCode());
            }

            if (!Objects.equals(entity.getHeaderId(), dto.getHeaderId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_do_header_id);
            }
            if (!Objects.equals(entity.getRefHeaderCode(), dto.getRefHeaderCode())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_so_header_id);
            }
            if (!Objects.equals(entity.getRefId(), dto.getRefId())) {
                throw new BusinessException(ValidationCode.do_transaction_not_change_so_transaction_id);
            }
        }

        validateBase(dto);
    }

    /*private void validate(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getHeaderId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_do_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getRefHeaderCode())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_header_id);
        }

        if (ObjectUtils.isEmpty(dto.getRefId())) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_so_transaction_id);
        }

        validateBase(dto);
    }*/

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

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByRefCodes(RequestContext context, BasicSearch search) {
        if (ObjectUtils.isEmpty(search.getRefCodes())) {
            return Collections.emptyList();
        }

        List<DoTransactionDTO> transactions =
                doTransactionRepo
                        .getByRefCodes(context.getCompanyId(), search.getRefCodes(), STATUS_APPROVED)
                        .toList();

        if (transactions.isEmpty()) {
            return transactions;
        }

        // Collect refCodes 1 lan
        Set<String> refCodes = transactions.stream()
                .map(DoTransactionDTO::getRefCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (refCodes.isEmpty()) {
            return transactions;
        }

        // Build search cho Inventory
        com.xdp.scm_inv.sdk.dto.search.BasicSearch invSearch =
                new com.xdp.scm_inv.sdk.dto.search.BasicSearch();
        invSearch.setTransaction(InventoryType.GI.name());
        invSearch.setRefCodes(refCodes);
        invSearch.setStatus(STATUS_APPROVED);

        Map<String, QuantitySummaryDTO> quantityMap =
                Optional.ofNullable(
                                sharedInvTransactionAPI.getQuantitySummary(context, invSearch)
                        )
                        .orElseGet(Collections::emptyList)
                        .stream()
                        .collect(Collectors.toMap(
                                QuantitySummaryDTO::getRefCode,
                                Function.identity(),
                                (a, b) -> a
                        ));

        // Gan du lieu
        transactions.forEach(tx -> tx.setQuantitySummaryDTO(quantityMap.get(tx.getRefCode())));

        return transactions;
    }

    @Transactional(readOnly = true)
    public Map<String, DoTransactionDTO> getByRefCodesAsMap(
            RequestContext context,
            BasicSearch search
    ) {
        return getByRefCodes(context, search)
                .stream()
                .collect(Collectors.toMap(
                        tx -> StringUtils.buildMultiKey(tx.getRefHeaderCode(), tx.getRefCode()),
                        Function.identity(),
                        (a, b) -> a
                ));
    }

    @Override
    protected List<DoTransactionDTO> listByHeaderIds(Long companyId, Long siteId, Set<Long> headerIds) {
        return doTransactionRepo.getListDataByHeaderIds(companyId, siteId, headerIds).toList();
    }

    @Override
    protected List<DoTransactionDTO> listByTransactionIds(Long companyId, Long siteId, Set<Long> transactionIds) {
        return doTransactionRepo.getListDataByTransactionIds(companyId, siteId, transactionIds).toList();
    }

    @Override
    protected Long getId(DoTransactionDTO dto) {
        return dto.getId();
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getListByForInv(RequestContext context, SiteRequest siteRequest) {
        List<DoTransactionDTO> list = super.getListByBase(context, siteRequest);
        processBindData(context, list, true);
        return list;
    }

    private void processBindData(RequestContext context, List<DoTransactionDTO> list, boolean hasRef) {
        if (ObjectUtils.isEmpty(list)) {
            return;
        }

        List<Long> itemIds = new ArrayList<>();
        List<InfoExchangeDTO> exchangeDTOs = new ArrayList<>();
        list.forEach(dto -> {
            if (hasRef) {
                // Bind du lieu cho FE do phai tu gan lai
                dto.setRefHeaderCode(dto.getHeaderCode());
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

        Map<Long, ItemDTO> itemDTOByMap = itemClient.getMapByIds(context, new HashSet<>(itemIds));
        List<InfoExchangeDTO> infoExchangeDTOs = sharedItemWarehouseAPI.getInfoExchanges(context, exchangeDTOs);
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

    private void processBindDataProjection(
            RequestContext context,
            List<DoTransactionProjection> list,
            boolean hasRef
    ) {
        if (ObjectUtils.isEmpty(list)) {
            return;
        }

        Set<Long> itemIds = new HashSet<>();
        Map<String, InfoExchangeDTO> exchangeRequestMap = new HashMap<>();

        for (DoTransactionProjection dto : list) {
            if (hasRef) {
                dto.setRefHeaderCode(dto.getHeaderCode());
                dto.setRefCode(dto.getCode());
                dto.setRefId(dto.getId());
            }

            Long itemId = dto.getItemId();

            if (itemId != null) {
                itemIds.add(itemId);
            }

            if (dto.getSiteId() != null
                    && dto.getWarehouseId() != null
                    && itemId != null) {

                String key = StringUtils.buildMultiKey(
                        dto.getSiteId(),
                        dto.getWarehouseId(),
                        itemId
                );

                exchangeRequestMap.putIfAbsent(
                        key,
                        InfoExchangeDTO.builder()
                                .siteId(dto.getSiteId())
                                .warehouseId(dto.getWarehouseId())
                                .itemId(itemId)
                                .build()
                );
            }
        }

        Map<Long, ItemDTO> itemDTOMap = ObjectUtils.isNotEmpty(itemIds)
                ? itemClient.getMapByIds(context, itemIds)
                : Collections.emptyMap();

        List<InfoExchangeDTO> infoExchangeDTOs = ObjectUtils.isNotEmpty(exchangeRequestMap)
                ? sharedItemWarehouseAPI.getInfoExchanges(
                context,
                new ArrayList<>(exchangeRequestMap.values())
        )
                : Collections.emptyList();

        Map<String, List<InfoExchangeDTO>> infoExchangeMap = infoExchangeDTOs.stream()
                .collect(Collectors.groupingBy(x ->
                        StringUtils.buildMultiKey(
                                x.getSiteId(),
                                x.getWarehouseId(),
                                x.getItemId()
                        )
                ));

        for (DoTransactionProjection dto : list) {
            ItemDTO itemDTO = itemDTOMap.get(dto.getItemId());

            if (itemDTO != null) {
                dto.setItemCode(itemDTO.getCode());
                dto.setItemName(itemDTO.getName());
                dto.setItemAccountId(itemDTO.getAccountId());
            }

            String key = StringUtils.buildMultiKey(
                    dto.getSiteId(),
                    dto.getWarehouseId(),
                    dto.getItemId()
            );

            dto.setInfoExchanges(
                    infoExchangeMap.getOrDefault(key, Collections.emptyList())
            );
        }
    }

}
