package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_inv.sdk.api.SharedInvTransactionAPI;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.client.SiteClient;
import com.xdp.scm_inv.sdk.client.WarehouseClient;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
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
import com.xdp.so.service.support.EntityReferenceResolver;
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
    final SiteClient siteClient;
    final WarehouseClient warehouseClient;
    final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    final SharedInvTransactionAPI sharedInvTransactionAPI;

    final EntityReferenceResolver entityReferenceResolver;

    @Transactional(readOnly = true)
    public Page<DoTransactionDTO> search(RequestContext context, DoTransactionSearch search, Pageable pageable) {
        Long itemId = entityReferenceResolver.resolveItemId(context, search.getItemId(), search.getItemCode());
        Long siteId = entityReferenceResolver.resolveSiteId(context, search.getSiteId(), search.getSiteCode());
        Long warehouseId = entityReferenceResolver.resolveWarehouseId(context, search.getWarehouseId(), search.getWarehouseCode());

        Page<DoTransactionDTO> page = doTransactionRepo.search(
                context.getCompanyId(),
                search.getDoHeaderId(),
                itemId,
                siteId,
                warehouseId,
                search.isRemainingStock(),
                search.getStatus(),
                pageable
        );

        List<DoTransactionDTO> list = page.getContent();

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

        if (!Objects.equals(doHeaderDTO.getStatus(), STATUS_NEW)) {
            return InfoResponse.builder().error(false).build();
        }

        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(context, BusinessType.DO.getValue(), doHeaderDTO, request);

        InfoResponse response = InfoResponse.builder().build();
        if (ObjectUtils.isNotEmpty(infoMessages)) {
            response.setError(true);
            response.setInfoMessages(infoMessages);
        }

        return response;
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
        DoTransactionDTO dto = doTransactionRepo.getByCode(context.getCompanyId(), code)
                .orElseThrow(() -> new EntityNotFoundException(DoTransactionDTO.class, code));
        processBindData(context, List.of(dto), false);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByCodes(RequestContext context, Set<String> codes) {
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByCodes(context.getCompanyId(), codes)) {
            List<DoTransactionDTO> list = stream.toList();
            processBindData(context, list, false);
            return list;
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByIds(RequestContext context, Set<Long> ids) {
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByIds(context.getCompanyId(), ids)) {
            List<DoTransactionDTO> list = stream.toList();
            processBindData(context, list, false);
            return list;
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByHeaderId(RequestContext context, Long headerId) {
        try (Stream<DoTransactionProjection> stream = doTransactionRepo.findByHeaderId(context.getCompanyId(), headerId)) {
            List<DoTransactionDTO> result = stream.map(DoTransactionDTO::toDTO).toList();
            processBindData(context, result, false);
            return result;
        }
    }

    @Transactional(readOnly = true)
    public List<DoTransactionDTO> getByHeaderCode(RequestContext context, String doHeaderCode) {
        List<DoTransactionDTO> transactions;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getDoTransactionDTOsBy(context.getCompanyId(), doHeaderCode, -1)) {
            transactions = stream.toList();
        }
        processBindData(context, transactions, false);
        return transactions;
    }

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

    private void validateBase(DoTransactionDTO dto) {
        if (ObjectUtils.isEmpty(dto.getItemCode()) && dto.getItemId() == null) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_item_code);
        }
        if (ObjectUtils.isEmpty(dto.getSiteCode()) && dto.getSiteId() == null) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_site_code);
        }
        if (ObjectUtils.isEmpty(dto.getWarehouseCode()) && dto.getWarehouseId() == null) {
            throw new BusinessException(ValidationCode.do_transaction_not_blank_warehouse_code);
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

        List<DoTransactionDTO> transactions;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByRefCodes(context.getCompanyId(), search.getRefCodes(), STATUS_APPROVED)) {
            transactions = stream.toList();
        }

        if (transactions.isEmpty()) {
            return transactions;
        }

        processBindData(context, transactions, false);

        Set<String> refCodes = transactions.stream()
                .map(DoTransactionDTO::getRefCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (refCodes.isEmpty()) {
            return transactions;
        }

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
    protected List<DoTransactionDTO> listByHeaderIds(Long companyId, String siteCode, Set<Long> headerIds) {
        RequestContext context = RequestContext.builder().companyId(companyId).build();
        Long siteId = entityReferenceResolver.resolveSiteId(context, null, siteCode);
        List<DoTransactionDTO> list;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getListDataByHeaderIds(companyId, siteId, headerIds)) {
            list = stream.toList();
        }
        processBindData(context, list, false);
        return list;
    }

    @Override
    protected List<DoTransactionDTO> listByTransactionIds(Long companyId, String siteCode, Set<Long> transactionIds) {
        RequestContext context = RequestContext.builder().companyId(companyId).build();
        Long siteId = entityReferenceResolver.resolveSiteId(context, null, siteCode);
        List<DoTransactionDTO> list;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getListDataByTransactionIds(companyId, siteId, transactionIds)) {
            list = stream.toList();
        }
        processBindData(context, list, false);
        return list;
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

    private void processBindData(
            RequestContext context,
            List<DoTransactionDTO> list,
            boolean hasRef
    ) {
        if (ObjectUtils.isEmpty(list)) {
            return;
        }

        // Collect all IDs cần resolve (1 pass duy nhất, không double-call)
        Set<Long> itemIds = new HashSet<>();
        Set<Long> siteIds = new HashSet<>();
        Set<Long> warehouseIds = new HashSet<>();
        Map<String, InfoExchangeDTO> exchangeRequestMap = new HashMap<>();

        for (DoTransactionDTO dto : list) {
            if (hasRef) {
                dto.setRefHeaderCode(dto.getHeaderCode());
                dto.setRefCode(dto.getCode());
                dto.setRefId(dto.getId());
            }
            if (dto.getItemId() != null) itemIds.add(dto.getItemId());
            if (dto.getSiteId() != null) siteIds.add(dto.getSiteId());
            if (dto.getWarehouseId() != null) warehouseIds.add(dto.getWarehouseId());
        }

        // Gọi mỗi client đúng 1 lần
        Map<Long, ItemDTO> itemById = itemIds.isEmpty()
                ? Collections.emptyMap()
                : itemClient.getMapByIds(context, itemIds);

        Map<Long, SiteDTO> siteById = siteIds.isEmpty()
                ? Collections.emptyMap()
                : siteClient.getMapByIds(context, siteIds);

        Map<Long, WarehouseDTO> warehouseById = warehouseIds.isEmpty()
                ? Collections.emptyMap()
                : warehouseClient.getMapByIds(context, warehouseIds);

        // Fill code/name/accountId và build exchangeRequestMap trong một pass
        for (DoTransactionDTO dto : list) {
            // Item: fill code + name + accountId từ itemId
            if (dto.getItemId() != null) {
                ItemDTO item = itemById.get(dto.getItemId());
                if (item != null) {
                    dto.setItemCode(item.getCode());
                    dto.setItemName(item.getName());
                    dto.setItemAccountId(item.getAccountId());
                }
            }

            // Site: fill code + name từ siteId
            if (dto.getSiteId() != null) {
                SiteDTO site = siteById.get(dto.getSiteId());
                if (site != null) {
                    dto.setSiteCode(site.getCode());
                    dto.setSiteName(site.getName());
                }
            }

            // Warehouse: fill code + name từ warehouseId
            if (dto.getWarehouseId() != null) {
                WarehouseDTO wh = warehouseById.get(dto.getWarehouseId());
                if (wh != null) {
                    dto.setWarehouseCode(wh.getCode());
                    dto.setWarehouseName(wh.getName());
                }
            }

            // Build exchange request key (sau khi đã có đủ code)
            String itemCode = dto.getItemCode();
            if (dto.getSiteCode() != null
                    && dto.getWarehouseCode() != null
                    && itemCode != null) {

                String key = StringUtils.buildMultiKey(
                        dto.getSiteCode(),
                        dto.getWarehouseCode(),
                        itemCode
                );

                exchangeRequestMap.putIfAbsent(
                        key,
                        InfoExchangeDTO.builder()
                                .siteCode(dto.getSiteCode())
                                .warehouseCode(dto.getWarehouseCode())
                                .itemCode(itemCode)
                                .build()
                );
            }
        }

        // Lấy thông tin exchange (lot/location/unit...)
        List<InfoExchangeDTO> infoExchangeDTOs = ObjectUtils.isNotEmpty(exchangeRequestMap)
                ? sharedItemWarehouseAPI.getInfoExchanges(
                context,
                new ArrayList<>(exchangeRequestMap.values())
        )
                : Collections.emptyList();

        Map<String, List<InfoExchangeDTO>> infoExchangeMap = infoExchangeDTOs.stream()
                .collect(Collectors.groupingBy(x ->
                        StringUtils.buildMultiKey(
                                x.getSiteCode(),
                                x.getWarehouseCode(),
                                x.getItemCode()
                        )
                ));

        for (DoTransactionDTO dto : list) {
            String key = StringUtils.buildMultiKey(
                    dto.getSiteCode(),
                    dto.getWarehouseCode(),
                    dto.getItemCode()
            );
            dto.setInfoExchanges(
                    infoExchangeMap.getOrDefault(key, Collections.emptyList())
            );
        }
    }

}
