package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.CompareUtil;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.md.sdk.dto.TransactionTypeDTO;
import com.xdp.md.sdk.shared.TransactionTypeSharedService;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemWarehouseDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.md.sdk.dto.WarehouseDTO;
import com.xdp.scm_inv.sdk.dto.search.ItemWarehouseSearch;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.RemainingInfoDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.projection.DoHeaderProjection;
import com.xdp.so.dto.projection.DoInvoiceReference;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.dto.projection.TaskCountResponse;
import com.xdp.so.dto.request.DoRequest;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.dto.response.DoResponse;
import com.xdp.so.dto.search.DoHeaderSearch;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.intergration.DoInventoryReservationClient;
import com.xdp.so.intergration.InventoryProcess;
import com.xdp.so.intergration.MasterDataService;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.intergration.MdStorageCatalog;
import com.xdp.so.model.*;
import com.xdp.so.repository.*;
import com.xdp.so.service.base.BaseRefUsageService;
import com.xdp.so.service.base.IBaseHeaderService;
import com.xdp.so.service.support.EntityReferenceResolver;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.BusinessType;
import com.xdp.so.utils.ApplicationConstants.ODOO;
import com.xdp.so.utils.StringUtils;
import com.xdp.so.utils.ValidateUtils;
import com.xdp.workflow.sdk.service.WorkflowService;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.STATUS_APPROVED;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoHeaderService
        extends BaseRefUsageService<SoTransactionDTO, DoTransactionDTO>
        implements IBaseHeaderService<DoHeaderDTO, DoHeaderSearch> {

    final DoHeaderRepo doHeaderRepo;
    final DoTransactionRepo doTransactionRepo;
    final SoTransactionRepo soTransactionRepo;
    final SoGroupRepo soGroupRepo;
    final SaleOrgRepo saleOrgRepo;
    final RefUsageRepo refUsageRepo;

    final LogSyncDataService logSyncDataService;
    final SupportService supportService;
    final WorkflowService workflowService;

    final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    final MdItemCatalog mdItemCatalog;
    final TransactionTypeSharedService transactionTypeSharedService;
    final MasterDataService masterDataService;

    final MdStorageCatalog mdStorageCatalog;

    final TransactionProcessor transactionProcessor;
    final InventoryProcess inventoryProcess;
    final DoDeliveryInfoService doDeliveryInfoService;
    final DoTransportInfoService doTransportInfoService;
    final DoInventoryReservationClient doInventoryReservations;
    final EntityReferenceResolver entityReferenceResolver;

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public void syncInventory(RequestContext context, Long headerId, boolean syncAuto) {
        // Lay thong tin Header
        DoHeaderDTO header = getById(context, headerId);
        header.setSyncAuto(syncAuto);

        if (ApplicationConstants.ODOO.VALUE_ODOO.getValue().equalsIgnoreCase(header.getTransaction())) {
            header.setOdoo(true);
        }

        // Lay thong tin Giao dich
        List<DoTransactionDTO> transactions;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByHeaderId(context.getCompanyId(), headerId)) {
            transactions = stream.toList();
        }
        if (ObjectUtils.isNotEmpty(transactions)) {
            entityReferenceResolver.fillCodesAndNames(context, transactions);
        }
        header.setTransactions(transactions);

        inventoryProcess.syncInventory(context, header);
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public void syncInventory(RequestContext context, DoHeaderDTO header) {
        header.setSyncAuto(true);
        if (ObjectUtils.isNotEmpty(header.getTransactions())) {
            entityReferenceResolver.fillCodesAndNames(context, header.getTransactions());
        }
        inventoryProcess.syncInventory(context, header);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoHeaderDTO> getList(RequestContext context, DoHeaderSearch search) {
        try (Stream<DoHeaderDTO> stream = doHeaderRepo.getList(context.getCompanyId(), search.getKeyword(), search.getStatus())) {
            return stream.toList();
        }
    }

    /*@Transactional(readOnly = true)
    public List<DoHeaderDTO> getListHasSO(RequestContext context, DoHeaderSearch search) {
        return doHeaderRepo.getListHasSO(
                context.getCompanyId(), context.getRequester(),
                search.getKeyword(), search.getTransCodes(),
                search.getCustomerCodes(), search.getFromDate(), search.getToDate(),
                search.getStatuses()
        ).toList();
    }*/

    @Override
    public List<DoHeaderDTO> export(RequestContext context, DoHeaderSearch search) {
        final Long cid = context.getCompanyId();
        final String uid = context.getRequester();

        List<DoHeaderDTO> headers;
        Set<Long> headerIds = search.getIds();

        if (ObjectUtils.isNotEmpty(headerIds)) {
            try (Stream<DoHeaderDTO> stream = doHeaderRepo.getByIds(cid, headerIds, -1)) {
                headers = stream.toList();
            }
        } else {
            if (search.getStatusWork() == -1) {
                try (Stream<DoHeaderProjection> stream = doHeaderRepo.listAll(
                        cid, uid,
                        search.getKeyword(),
                        search.getTransCodes(),
                        search.getCustomerCodes(),
                        search.getFromDate(),
                        search.getToDate(),
                        search.getFromDocumentDate(),
                        search.getToDocumentDate(),
                        search.getFromTotalAmount(),
                        search.getToTotalAmount(),
                        search.getCreators(),
                        search.getStatuses()
                )) {
                    headers = stream.map(DoHeaderDTO::toDTO).toList();
                }
            } else {
                try (Stream<DoHeaderDTO> stream = doHeaderRepo.listWithTask(
                        cid, uid,
                        search.getKeyword(),
                        search.getTransCodes(),
                        search.getCustomerCodes(),
                        search.getFromDate(),
                        search.getToDate(),
                        search.getFromDocumentDate(),
                        search.getToDocumentDate(),
                        search.getFromTotalAmount(),
                        search.getToTotalAmount(),
                        search.getCreators(),
                        search.getStatuses(),
                        search.getStatusWork()
                )) {
                    headers = stream.toList();
                }
            }

            headerIds = headers.stream()
                    .map(DoHeaderDTO::getId)
                    .collect(Collectors.toSet());
        }

        if (ObjectUtils.isEmpty(headerIds)) {
            return headers;
        }

        // Lay transaction theo headerId
        Map<Long, List<DoTransactionDTO>> transactionByHeaderId;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByIds(cid, headerIds)) {
            transactionByHeaderId = stream.collect(Collectors.groupingBy(DoTransactionDTO::getHeaderId));
        }

        // Gan transaction vao header
        headers.forEach(h -> h.setTransactions(transactionByHeaderId.getOrDefault(h.getId(), Collections.emptyList())));
        enrichInvoiceCodes(cid, headers);
        return headers;
    }

    @Override
    @Transactional(readOnly = true)
    public DoHeaderDTO getById(RequestContext context, Long id) {
        DoHeaderDTO dto = doHeaderRepo.getById(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoHeaderDTO.class, id));
        dto.buildConfigWorkflow();
        dto.setDeliveryInfos(doDeliveryInfoService.getByDoHeaderId(context, id));
        dto.setTransportInfo(doTransportInfoService.getByDoHeaderId(context, id));
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public DoHeaderDTO getByCode(RequestContext context, String code) {
        return doHeaderRepo.getByCode(context.getCompanyId(), code)
                .orElseThrow(() -> new EntityNotFoundException(DoHeaderDTO.class, code));
    }

    @Override
    public TaskCountResponse countTask(RequestContext context) {
        return doHeaderRepo.countTaskSummary(context.getCompanyId(), context.getRequester());
    }

    @Transactional(readOnly = true)
    public Page<DoHeaderDTO> search(RequestContext context, DoHeaderSearch search, Pageable pageable) {
        Page<DoHeaderDTO> page;
        if (search.getStatusWork() == -1) {
            page = doHeaderRepo.searchAll(
                    context.getCompanyId(),
                    context.getRequester(),
                    search.getKeyword(),
                    search.getTransCodes(),
                    search.getCustomerCodes(),
                    search.getFromDate(),
                    search.getToDate(),
                    search.getFromDocumentDate(),
                    search.getToDocumentDate(),
                    search.getFromTotalAmount(),
                    search.getToTotalAmount(),
                    search.getCreators(),
                    search.getStatuses(),
                    pageable
            ).map(DoHeaderDTO::toDTO);
        } else {
            page = doHeaderRepo.searchWithTask(
                    context.getCompanyId(),
                    context.getRequester(),
                    search.getKeyword(),
                    search.getTransCodes(),
                    search.getCustomerCodes(),
                    search.getFromDate(),
                    search.getToDate(),
                    search.getFromDocumentDate(),
                    search.getToDocumentDate(),
                    search.getFromTotalAmount(),
                    search.getToTotalAmount(),
                    search.getCreators(),
                    search.getStatuses(),
                    search.getStatusWork(),
                    pageable
            );
        }
        enrichInvoiceCodes(context.getCompanyId(), page.getContent());
        return page;
    }

    private void enrichInvoiceCodes(Long companyId, List<DoHeaderDTO> headers) {
        if (ObjectUtils.isEmpty(headers)) {
            return;
        }
        Set<String> doCodes = headers.stream()
                .map(DoHeaderDTO::getCode)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (doCodes.isEmpty()) {
            return;
        }
        List<DoInvoiceReference> refs = refUsageRepo.findDoInvoiceReferences(companyId, doCodes);
        if (ObjectUtils.isEmpty(refs)) {
            return;
        }
        Map<String, List<String>> invoiceMap = refs.stream()
                .filter(r -> StringUtils.isNotBlank(r.sourceCode()) && StringUtils.isNotBlank(r.targetCode()))
                .collect(Collectors.groupingBy(
                        DoInvoiceReference::sourceCode,
                        LinkedHashMap::new,
                        Collectors.mapping(DoInvoiceReference::targetCode, Collectors.toList())
                ));
        for (DoHeaderDTO header : headers) {
            if (header != null && header.getCode() != null) {
                header.setInvoiceCodes(invoiceMap.getOrDefault(header.getCode(), Collections.emptyList()));
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<DoHeaderDTO> searchForRef(
            RequestContext context,
            String keyword,
            boolean remainingStock,
            Pageable pageable
    ) {
        keyword = Optional.ofNullable(keyword).orElse("#");

        return doHeaderRepo.searchForRef(
                context.getCompanyId(),
                keyword,
                remainingStock,
                pageable
        ).map(DoHeaderDTO::toDTO);
    }

    @Transactional(readOnly = true)
    public List<DoHeaderDTO> getListByForInvoice(RequestContext context, DoHeaderSearch search) {
        Set<String> customerCodes = ObjectUtils.isEmpty(search.getCustomerCodes()) ? Set.of("#") : search.getCustomerCodes();
        Set<String> soHeaderCodes = ObjectUtils.isEmpty(search.getSoHeaderCodes()) ? Set.of("#") : search.getSoHeaderCodes();
        Set<String> doHeaderCodes = ObjectUtils.isEmpty(search.getDoHeaderCodes()) ? Set.of("#") : search.getDoHeaderCodes();

        List<DoTransactionDTO> list;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getListBy(
                context.getCompanyId(),
                customerCodes,
                soHeaderCodes,
                doHeaderCodes,
                search.getFromTransDate(),
                search.getToTransDate(),
                STATUS_APPROVED
        )) {
            list = stream.toList();
        }

        if (list.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> transIds = list.stream().map(DoTransactionDTO::getId).collect(Collectors.toSet());
        Set<String> headerCodes = list.stream().map(DoTransactionDTO::getHeaderCode).collect(Collectors.toSet());

        Map<Long, BigDecimal> invoicedMap;
        try (Stream<InventoryUsageSummary> stream = refUsageRepo.sumDoInvoiceUsage(context.getCompanyId(), transIds, headerCodes)) {
            invoicedMap = stream.collect(Collectors.toMap(
                    InventoryUsageSummary::sourceTransId,
                    InventoryUsageSummary::quantity,
                    BigDecimal::add
            ));
        }

        List<DoTransactionDTO> availableTransactions = new ArrayList<>();
        for (DoTransactionDTO dot : list) {
            BigDecimal totalQty = Optional.ofNullable(dot.getQuantity()).orElse(BigDecimal.ZERO);
            BigDecimal invoicedQty = invoicedMap.getOrDefault(dot.getId(), BigDecimal.ZERO);
            BigDecimal remainingQty = totalQty.subtract(invoicedQty);

            if (remainingQty.compareTo(BigDecimal.ZERO) > 0) {
                RemainingInfoDTO remainingInfo = RemainingInfoDTO.builder()
                        .totalQuantity(totalQty)
                        .draftQuantity(BigDecimal.ZERO)
                        .usedQuantity(invoicedQty)
                        .remainingQuantity(remainingQty)
                        .build();
                dot.setRemainingInfo(remainingInfo);
                dot.setQuantity(remainingQty);
                availableTransactions.add(dot);
            }
        }

        if (availableTransactions.isEmpty()) {
            return Collections.emptyList();
        }

        // Gom nhom theo headerId
        Map<Long, List<DoTransactionDTO>> grouped = availableTransactions
                .stream()
                .collect(Collectors.groupingBy(DoTransactionDTO::getHeaderId, LinkedHashMap::new, Collectors.toList()));

        try (Stream<DoHeaderDTO> stream = doHeaderRepo.getByIds(context.getCompanyId(), grouped.keySet(), STATUS_APPROVED)) {
            return stream.peek(header -> {
                List<DoTransactionDTO> transactions = grouped.getOrDefault(header.getId(), Collections.emptyList());
                if (ObjectUtils.isNotEmpty(transactions)) {
                    entityReferenceResolver.fillCodesAndNames(context, transactions);
                }
                header.setTransactions(transactions);
            }).toList();
        }
    }

    @Transactional
    public DoHeader create(RequestContext context, DoHeaderDTO dto) {
        dto.setCode(generateCode(context, dto));
        // Validate du lieu
        validate(dto);
        // Validate du lieu TransType
        validateAndBindTransactionType(context, dto);
        DoHeader entity = DoHeader.create(context, dto);

        // Kiem tra chan ky
        supportService.checkIsOpenPeriod(context, ApplicationConstants.MODULE_ID.SO, entity.getDocumentDate());

        return doHeaderRepo.save(entity);
    }

    @Transactional
    public DoHeaderDTO createByOdoo(RequestContext context, DoHeaderDTO dto) throws Exception {
        // Generate code
        dto.setCode(generateCode(context, dto));

        // Validate header
        validateOdoo(context, dto);

        List<DoTransactionDTO> transactionDTOs = dto.getTransactions();
        if (ObjectUtils.isEmpty(transactionDTOs)) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.so_header_not_blank_transaction
            );
        }

        // Kiem tra chung tu da ton tai
        if (doHeaderRepo.existsAllByCompanyIdAndRefCode(context.getCompanyId(), dto.getRefCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_exists_data);
        }

        // Kiem tra chung tu tham chieu goc (Neu co)
        String relatedRef = dto.getRelatedRef();
        if (ObjectUtils.isNotEmpty(relatedRef)
                && !doHeaderRepo.existsAllByCompanyIdAndRefCode(context.getCompanyId(), relatedRef)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_validate_not_found_data_related_ref);
        }

        // Preload & validate reference data (1 lan)
        Map<String, ItemDTO> itemByCode = loadItems(context, transactionDTOs);
        WarehouseDTO warehouse = loadWarehouse(context);
        SiteDTO site = loadSite(context);
        SoGroup soGroup = loadSaleGroup(context);
        SaleOrg saleOrg = loadSaleOrg(context);

        // Create & save header
        DoHeader header = DoHeader.createByOdoo(context, dto);
        header.setSaleGroupId(ObjectUtils.isNotEmpty(soGroup) ? soGroup.getId() : null);
        header.setSaleOrgId(ObjectUtils.isNotEmpty(saleOrg) ? saleOrg.getId() : null);

        // Du lieu Ton kho
        ItemWarehouseSearch search = ItemWarehouseSearch.builder()
                .siteCodes(Set.of(site.getCode()))
                .warehouseCodes(Set.of(warehouse.getCode()))
                .itemCodes(itemByCode.keySet())
                .build();
        Map<String, ItemWarehouseDTO> itemWarehouseDTOMap = sharedItemWarehouseAPI.getByMap(context, search);

        // Kiem tra vuot ton kho
        Map<String, BigDecimal> checkExceedItemWarehouse = new HashMap<>();

        // Total Amount
        AtomicReference<BigDecimal> totalAmount = new AtomicReference<>(BigDecimal.ZERO);

        // Create transactions
        List<DoTransaction> transactions = transactionDTOs.stream()
                .map(data -> {
                    DoTransaction transaction = buildTransaction(
                            context, header, data, site, warehouse, itemByCode,
                            itemWarehouseDTOMap, checkExceedItemWarehouse
                    );
                    BigDecimal amount = transaction.getTotalAmount();
                    transaction.setTotalAmount(amount);

                    totalAmount.updateAndGet(v -> v.add(amount));

                    return transaction;
                })
                .toList();

        BigDecimal finalTotalAmount = totalAmount.get();

        // Save header
        header.setTotalAmount(finalTotalAmount);
        doHeaderRepo.save(header);

        // Save transactions
        doTransactionRepo.saveAll(transactions);

        // Build result
        DoHeaderDTO result = buildResult(header, transactions);
        result.setOdoo(true);

        // Sync inventory
        syncInventory(context, result);

        return result;
    }

    @Transactional
    public List<DoHeaderDTO> createByOdooBatch(RequestContext context, List<DoHeaderDTO> DTOs)
            throws Exception {
        if (ObjectUtils.isEmpty(DTOs)) {
            return Collections.emptyList();
        }

        // Validate du lieu Type
        validateSingleType(DTOs);

        // Validate du lieu
        for (DoHeaderDTO dto : DTOs) {
            dto.setCode(generateCode(context, dto));
            validateOdoo(context, dto);

            if (ObjectUtils.isEmpty(dto.getTransactions())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.so_header_not_blank_transaction);
            }
        }

        // Check trung
        Set<String> refCodes = DTOs.stream()
                .map(DoHeaderDTO::getRefCode)
                .collect(Collectors.toSet());

        if (doHeaderRepo.existsAllByCompanyIdAndRefCodeIn(context.getCompanyId(), refCodes)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_exists_data);
        }

        // Lay danh sach
        List<DoTransactionDTO> allTransactions = DTOs.stream()
                .flatMap(dto -> dto.getTransactions().stream())
                .toList();

        Map<String, ItemDTO> itemByCode = loadItems(context, allTransactions);

        WarehouseDTO warehouse = loadWarehouse(context);
        SiteDTO site = loadSite(context);
        SoGroup soGroup = loadSaleGroup(context);
        SaleOrg saleOrg = loadSaleOrg(context);

        ItemWarehouseSearch search = ItemWarehouseSearch.builder()
                .siteCodes(Set.of(site.getCode()))
                .warehouseCodes(Set.of(warehouse.getCode()))
                .itemCodes(itemByCode.keySet())
                .build();

        Map<String, ItemWarehouseDTO> itemWarehouseDTOMap = sharedItemWarehouseAPI.getByMap(context, search);

        // Build Header & Transaction
        List<DoHeader> headers = new ArrayList<>();
        List<DoTransaction> transactions = new ArrayList<>();

        Map<String, BigDecimal> checkExceedItemWarehouse = new HashMap<>();

        for (DoHeaderDTO dto : DTOs) {
            DoHeader header = DoHeader.createByOdoo(context, dto);
            header.setSaleGroupId(ObjectUtils.isNotEmpty(soGroup) ? soGroup.getId() : null);
            header.setSaleOrgId(ObjectUtils.isNotEmpty(saleOrg) ? saleOrg.getId() : null);

            headers.add(header);

            BigDecimal totalAmount = BigDecimal.ZERO;

            for (DoTransactionDTO transactionDTO : dto.getTransactions()) {
                DoTransaction transaction = buildTransaction(
                        context, header, transactionDTO, site, warehouse, itemByCode,
                        itemWarehouseDTOMap, checkExceedItemWarehouse
                );

                BigDecimal amount = transaction.getTotalAmount();
                transaction.setTotalAmount(amount);
                totalAmount = totalAmount.add(amount);

                transactions.add(transaction);
            }

            header.setTotalAmount(totalAmount);
        }

        // Luu du lieu
        doHeaderRepo.saveAll(headers);
        doTransactionRepo.saveAll(transactions);

        // Lay ket qua
        List<DoHeaderDTO> results = headers.stream()
                .map(dto -> buildResult(
                        dto,
                        transactions.stream()
                                .filter(t -> t.getHeaderId().equals(dto.getId()))
                                .toList()
                ))
                .peek(r -> r.setOdoo(true))
                .toList();

        // Dong bo sang kho
        for (DoHeaderDTO r : results) {
            syncInventory(context, r);
        }

        return results;
    }

    @Transactional
    public DoHeader update(RequestContext context, Long id, DoHeaderDTO dto) {
        DoHeader entity = findById(context, id);
        validate(dto, entity);
        entity.update(context, dto);

        // Kiem tra chan ky
        supportService.checkIsOpenPeriod(context, ApplicationConstants.MODULE_ID.SO, entity.getDocumentDate());

        return doHeaderRepo.save(entity);
    }

    @Transactional
    public DoResponse createV2(RequestContext context, DoRequest request) {
        if (ObjectUtils.isEmpty(request) || ObjectUtils.isEmpty(request.getHeader())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.request_required);
        }

        DoHeaderDTO dto = request.getHeader();
        dto.init(context);
        dto.setCode(generateCode(context, dto));

        validate(dto);

        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(
                context,
                ApplicationConstants.BusinessType.DO.getValue(),
                dto,
                request.getItem()
        );
        dto.setDeliveryInfos(doDeliveryInfoService.save(context, dto.getId(), dto.getDeliveryInfos()));
        dto.setTransportInfo(doTransportInfoService.save(context, dto.getId(), dto.getTransportInfo()));

        return new DoResponse().buildInfoResponse(dto, infoMessages);
    }

    @Transactional
    public DoResponse updateV2(RequestContext context, Long id, DoRequest request) {
        if (ObjectUtils.isEmpty(request) || ObjectUtils.isEmpty(request.getHeader())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.request_required);
        }

        DoHeaderDTO exists = getById(context, id);
        DoHeaderDTO dto = request.getHeader();

        validate(dto, exists);
        exists.update(context, dto);

        Map<Long, List<InfoMessageDTO>> infoMessages = transactionProcessor.process(
                context,
                ApplicationConstants.BusinessType.DO.getValue(),
                exists,
                request.getItem()
        );
        exists.setDeliveryInfos(doDeliveryInfoService.save(context, exists.getId(), dto.getDeliveryInfos()));
        exists.setTransportInfo(doTransportInfoService.save(context, exists.getId(), dto.getTransportInfo()));

        return new DoResponse().buildInfoResponse(exists, infoMessages);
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
    public List<DoHeader> getByIds(RequestContext context, Set<Long> ids) {
        try (Stream<DoHeader> stream = doHeaderRepo.findByCompanyIdAndIdIn(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    /**
     * Đồng bộ giữ tồn kho cho giao dịch DO.
     * Khi cancel = false: Kế thừa giữ từ SO hoặc khóa tồn kho tự do.
     * Khi cancel = true: Hoàn trả giữ hàng về SO gốc (7A) hoặc tồn tự do kho (7B).
     */
    public void processDoTransactionWithWarehouse(
            RequestContext context,
            DoHeader entity,
            List<DoTransactionDTO> DTOs,
            boolean cancel
    ) {
        if (!Boolean.TRUE.equals(entity.getIsKeepStock()) || ObjectUtils.isEmpty(DTOs)) {
            return;
        }
        List<BaseTransactionDTO> baseTransactions = mapToBaseTransactions(context, entity, DTOs);
        if (cancel) {
            doInventoryReservations.release(context, entity.getCode(), baseTransactions);
        } else {
            doInventoryReservations.reserve(context, entity.getCode(), baseTransactions);
        }
    }

    private List<BaseTransactionDTO> mapToBaseTransactions(RequestContext context, DoHeader entity, List<DoTransactionDTO> transactionDTOs) {
        if (transactionDTOs == null) {
            return Collections.emptyList();
        }
        if (context != null && ObjectUtils.isNotEmpty(transactionDTOs)) {
            boolean needsResolve = transactionDTOs.stream().anyMatch(t ->
                    (ObjectUtils.isEmpty(t.getItemCode()) && t.getItemId() != null)
                    || (ObjectUtils.isEmpty(t.getWarehouseCode()) && t.getWarehouseId() != null)
                    || (ObjectUtils.isEmpty(t.getSiteCode()) && t.getSiteId() != null)
            );
            if (needsResolve) {
                entityReferenceResolver.fillCodesAndNames(context, transactionDTOs);
            }
        }
        List<BaseTransactionDTO> list = new ArrayList<>();
        for (DoTransactionDTO tx : transactionDTOs) {
            list.add((BaseTransactionDTO) BaseTransactionDTO.builder()
                    .id(tx.getId())
                    .code(tx.getCode())
                    .headerId(entity.getId())
                    .headerCode(entity.getCode())
                    .itemId(tx.getItemId())
                    .itemCode(tx.getItemCode())
                    .itemName(tx.getItemName())
                    .siteId(tx.getSiteId())
                    .siteCode(tx.getSiteCode())
                    .siteName(tx.getSiteName())
                    .warehouseId(tx.getWarehouseId())
                    .warehouseCode(tx.getWarehouseCode())
                    .warehouseName(tx.getWarehouseName())
                    .locationId(tx.getLocationId())
                    .locationCode(tx.getLocationCode())
                    .quantity(tx.getQuantity())
                    .unit(tx.getUnit())
                    .refId(tx.getRefId())
                    .refCode(tx.getRefCode())
                    .refHeaderCode(tx.getRefHeaderCode())
                    .build());
        }
        return list;
    }

    /**
     * Gửi duyệt DO:
     * 1. Khởi tạo workflow.
     * 2. Lưu ref_usage SO–DO.
     * 3. Chuyển quyền giữ hàng từ SO sang DO (hoặc giữ kho nếu DO tự giữ) qua Kho processDO.
     * 4. Cập nhật trạng thái DO sang PENDING.
     * 5. Cập nhật remain quantity cho các SO liên quan.
     */
    @Transactional
    public DoHeader startRequest(RequestContext context, Long id) {
        // Lay entity
        DoHeader entity = doHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, id));

        // Validate
        ValidateUtils.validateStatus(entity.getStatus());

        // Kiem tra chan ky
        supportService.checkIsOpenPeriod(context, ApplicationConstants.MODULE_ID.SO, entity.getDocumentDate());

        // Giao dich
        List<DoTransactionDTO> transactionDTOs;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByHeaderId(context.getCompanyId(), id)) {
            transactionDTOs = stream.toList();
        }
        if (ObjectUtils.isEmpty(transactionDTOs)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_transaction);
        }
        entityReferenceResolver.fillCodesAndNames(context, transactionDTOs);

        Set<String> refHeaderCodes = transactionDTOs.stream()
                .map(DoTransactionDTO::getRefHeaderCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Gui Workflow (Co the fail)
        String entityName = StringUtils.toEntityName(DoHeader.class);

        boolean workflowStarted = false;
        boolean refUsageCreated = false;
        boolean warehouseProcessed = false;
        List<BaseTransactionDTO> baseTransactions = Collections.emptyList();

        // 1. Start Workflow
        try {
            Map<String, Object> variables = MapUtils.processMapperData(
                    JsonObject.mapFrom(entity).getMap()
            );

            workflowService.startRequest(
                    context,
                    entity.getId(),
                    entityName,
                    ApplicationConstants.WorkflowRootType.DO.name(),
                    entity.getName(),
                    variables
            );
            workflowStarted = true;
        } catch (Exception ex) {
            log.error("---> Start Workflow FAILED: {}", ex.getMessage(), ex);
            throw new BusinessException(ex.getMessage());
        }

        // 2. Save RefUsage
        try {
            handleRefUsage(
                    context,
                    entity.getTransType(),
                    entity.getCode(),
                    entity.getId(),
                    BaseRefUsageService.ActionType.SAVE,
                    false
            );
            refUsageCreated = true;
        } catch (Exception ex) {
            rollbackWorkflow(context, entity, entityName, workflowStarted);

            log.error("---> Save RefUsage FAILED: {}", ex.getMessage(), ex);
            throw new BusinessException(ex.getMessage());
        }

        // 3. Giữ hàng Kho cho DO (Chuyển giữ từ SO sang DO hoặc giữ tồn tự do)
        if (Boolean.TRUE.equals(entity.getIsKeepStock())) {
            baseTransactions = mapToBaseTransactions(context, entity, transactionDTOs);
            try {
                doInventoryReservations.reserve(context, entity.getCode(), baseTransactions);
                warehouseProcessed = true;
            } catch (Exception ex) {
                rollbackRefUsage(context, entity, refUsageCreated);
                rollbackWorkflow(context, entity, entityName, workflowStarted);

                log.error("---> Reserve Warehouse DO FAILED: {}", ex.getMessage(), ex);
                throw (ex instanceof BusinessException be) ? be : new BusinessException(ex.getMessage());
            }
        }

        // 4. Cap nhat status PENDING
        try {
            entity.setStatus(ApplicationConstants.STATUS_PENDING);
            entity = doHeaderRepo.save(entity);
        } catch (Exception ex) {
            rollbackWarehouse(context, entity, warehouseProcessed, baseTransactions);
            rollbackRefUsage(context, entity, refUsageCreated);
            rollbackWorkflow(context, entity, entityName, workflowStarted);

            log.error("---> Update Status FAILED: {}", ex.getMessage(), ex);
            throw new BusinessException(ex.getMessage());
        }

        // 5. Update Remain
        try {
            if (ObjectUtils.isNotEmpty(refHeaderCodes)) {
                int countUpdateRemain = doTransactionRepo.updateUsedRemainQtyAtTime(
                        context.getCompanyId(),
                        refHeaderCodes
                );

                log.warn(
                        "---> DoHeaderService.startRequest() ---> Update Remain Count: {}, by HeaderCodes: {}",
                        countUpdateRemain,
                        String.join(", ", refHeaderCodes)
                );
            }
        } catch (Exception ex) {
            rollbackWarehouse(context, entity, warehouseProcessed, baseTransactions);
            rollbackRefUsage(context, entity, refUsageCreated);
            rollbackWorkflow(context, entity, entityName, workflowStarted);

            log.error("---> Update Remain FAILED: {}", ex.getMessage(), ex);
            throw new BusinessException(ex.getMessage());
        }

        return entity;
    }

    private void rollbackWarehouse(
            RequestContext context,
            DoHeader entity,
            boolean warehouseProcessed,
            List<BaseTransactionDTO> baseTransactions
    ) {
        if (!warehouseProcessed || ObjectUtils.isEmpty(baseTransactions)) {
            return;
        }

        try {
            doInventoryReservations.release(context, entity.getCode(), baseTransactions);
        } catch (Exception ex) {
            log.error("---> Rollback Warehouse DO FAILED: {}", ex.getMessage(), ex);
        }
    }

    private void rollbackWorkflow(
            RequestContext context,
            DoHeader entity,
            String entityName,
            boolean workflowStarted
    ) {
        if (!workflowStarted) {
            return;
        }

        try {
            workflowService.cancelRequest(
                    context,
                    entity.getId(),
                    entityName,
                    ApplicationConstants.WorkflowRootType.DO.name()
            );
        } catch (Exception ex) {
            log.error("---> Rollback Workflow FAILED: {}", ex.getMessage(), ex);
        }
    }

    private void rollbackRefUsage(RequestContext context, DoHeader entity, boolean refUsageCreated) {
        if (!refUsageCreated) {
            return;
        }

        try {
            handleRefUsage(
                    context,
                    entity.getTransType(),
                    entity.getCode(),
                    entity.getId(),
                    BaseRefUsageService.ActionType.CANCEL,
                    false
            );
        } catch (Exception ex) {
            log.error("---> Rollback RefUsage FAILED: {}", ex.getMessage(), ex);
        }
    }

    @Transactional
    public DoHeader cancelRequest(RequestContext context, Integer status, WorkflowRequest request) {
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);
        Integer processStatus = Optional.ofNullable(status).orElse(ApplicationConstants.STATUS_CANCELLED);

        // Validate trang thai
        ValidateUtils.validateStatusCancel(processStatus);

        // Lay entity
        DoHeader entity = doHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), rootId)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, rootId));

        Integer prevStatus = entity.getStatus();

        try {
            // Neu NEW → update truc tiep khong can qua workflow
            if (Objects.equals(prevStatus, ApplicationConstants.STATUS_NEW)) {
                entity.setStatus(processStatus);
                doHeaderRepo.save(entity);
                return entity;
            }

            // Xu ly huy du lieu so luong tham chieu
            handleRefUsage(context, entity.getTransType(), entity.getCode(), entity.getId(), ActionType.CANCEL, false);

            // Workflow cancel
            String entityName = StringUtils.toEntityName(DoHeader.class);
            workflowService.cancelRequest(
                    context, entity.getId(), entityName, ApplicationConstants.WorkflowRootType.DO.name());

            // Hoàn trả giữ hàng Kho (Case 7A: hoàn trả về SO gốc; Case 7B: trả về kho tự do)
            if (Boolean.TRUE.equals(entity.getIsKeepStock())) {
                List<DoTransactionDTO> transactionDTOs;
                try (Stream<DoTransactionDTO> stream = doTransactionRepo.getByHeaderId(context.getCompanyId(), rootId)) {
                    transactionDTOs = stream.toList();
                }
                if (ObjectUtils.isNotEmpty(transactionDTOs)) {
                    entityReferenceResolver.fillCodesAndNames(context, transactionDTOs);
                    List<BaseTransactionDTO> baseTransactions = mapToBaseTransactions(context, entity, transactionDTOs);
                    doInventoryReservations.release(context, entity.getCode(), baseTransactions);
                }
            }

            // Cap nhap du lieu
            entity.setStatus(processStatus);
            doHeaderRepo.save(entity);

            return entity;
        } catch (Exception e) {
            log.error("---> DoHeaderService.cancelRequest() ---> Error: {}", e.getMessage(), e);
            throw new BusinessException(e);
        }
    }

    @Transactional
    public void finishRequest(RequestContext context, Integer status, WorkflowRequest request) {
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);

        ValidateUtils.validateInput(rootId);

        DoHeader entity = doHeaderRepo.findByCompanyIdAndId(context.getCompanyId(), rootId)
                .orElseThrow(() -> new EntityNotFoundException(DoHeader.class, rootId));

        try {
            entity.setStatus(status);

            // DO được duyệt chỉ trở thành nguồn tham chiếu. Kho tự lập GI và kiểm
            // DO → SO → lượng giữ/tồn khi lưu, gửi duyệt; không tự sinh GI ở callback này.

            doHeaderRepo.save(entity);

        } catch (Exception e) {
            log.error("---> DoHeaderService.finishRequest() ---> Error: {}", e.getMessage(), e);
            throw new BusinessException(e);
        }
    }

    @Transactional
    public boolean syncInventoryWithLog(RequestContext context, DoHeader entity) {
        Instant start = Instant.now();
        String method = "DoHeaderService ---> finishRequest() ---> Type: " + entity.getType();

        LogSyncData logSyncData = LogSyncData.of(
                context,
                entity.getCode(),
                method,
                Optional.ofNullable(entity.getType()).orElse(entity.getTransType()),
                ApplicationConstants.LogSyncDataStatus.INIT.name()
        );

        boolean success = false;

        try {
            supportService.checkIsOpenPeriod(
                    context,
                    ApplicationConstants.MODULE_ID.SO,
                    entity.getDocumentDate()
            );

            log.info("---> DoHeaderService.finishRequest() ---> Process Calculation for HeaderCode: {}, TransType: {}",
                    entity.getCode(), entity.getTransType());

            syncInventory(context, entity.getId(), true);
            success = true;

            return true;
        } catch (Exception e) {
            logSyncData.setStatus(ApplicationConstants.ENTITY_INACTIVE);
            logSyncData.setState(ApplicationConstants.LogSyncDataStatus.ERROR.name());
            logSyncData.setMessageError(e.getMessage());
            logSyncData.setStackTrace(ExceptionUtils.getStackTrace(e));

            log.error("---> DoHeaderService.finishRequest() ---> Exception: {}", e.getMessage(), e);
            return false;

        } finally {
            Instant end = Instant.now();

            logSyncData.setEndDate(end);
            double timeSyncSeconds = Duration.between(start, end).toMillis() / 1000.0;
            logSyncData.setTimeSync(timeSyncSeconds);
            logSyncData.setModifiedDate(end);
            logSyncData.setUpdateBy(context.getRequester());

            if (success) {
                logSyncData.setState(ApplicationConstants.LogSyncDataStatus.SUCCESS.name());
            }

            logSyncDataService.saveLog(logSyncData);
        }
    }

    private void validateOdoo(RequestContext context, DoHeaderDTO dto) throws Exception {
        if (ObjectUtils.isEmpty(dto.getRefCode())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_ref_code);
        }
        if (ObjectUtils.isEmpty(dto.getCurrency())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_currency);
        }
        if (ObjectUtils.isEmpty(dto.getExchangeRate())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_exchange_rate);
        }
        if (ObjectUtils.isEmpty(dto.getTransDate())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_trans_date);
        } else {
            JsonObject period = masterDataService.fetchPeriod(context, dto.getTransDate());
            String periodCode = ObjectUtils.isNotEmpty(period) ? period.getString("code") : null;
            if (ObjectUtils.isEmpty(periodCode)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_period);
            }
            dto.setPeriod(periodCode);
        }

        // Validate du lieu Type
        ODOO type = ODOO.fromValueRequired(dto.getType());
        if (type == ODOO.RETURN && ObjectUtils.isEmpty(dto.getRelatedRef())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_type_return_related_ref);
        }

        if (Objects.equals(dto.getRefCode(), dto.getRelatedRef())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_invalid_same_ref_code_with_related_ref);
        }

        dto.setTransCode(ApplicationConstants.ODOO.getTypeByValue(dto.getType()));

        // Validate du lieu TransType
        validateAndBindTransactionType(context, dto);
    }

    private void validateSingleType(List<DoHeaderDTO> DTOs) {
        Set<String> types = DTOs.stream()
                .map(DoHeaderDTO::getType)
                .filter(ObjectUtils::isNotEmpty)
                .collect(Collectors.toSet());

        if (types.size() > 1) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_invalid_same_type);
        }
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

    private void validate(DoHeaderDTO dto, DoHeaderDTO exits) {
        validateRequired(dto.getTransCode(), dto.getTransDate(), dto.getPeriod(), dto.getCurrency(), dto.getExchangeRate());

        if (ObjectUtils.isNotEmpty(exits)) {
            if (!Objects.equals(dto.getCode(), exits.getCode())) {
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

    private void validateHasTransaction(RequestContext context, Long headerId) {
        boolean exists = doTransactionRepo.existsByCompanyIdAndHeaderId(context.getCompanyId(), headerId);
        if (!exists) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_not_blank_transaction);
        }
    }

    private void validateAndBindTransactionType(RequestContext context, DoHeaderDTO dto) {
        TransactionTypeDTO typeDTO = transactionTypeSharedService.getByCode(
                context.getCompanyId(),
                context.getRequester(),
                dto.getTransCode()
        );

        if (ObjectUtils.isEmpty(typeDTO)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_validate_not_found_transaction_type);
        }

        String type = typeDTO.getType();
        if (StringUtils.isBlank(type)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_header_validate_not_found_trans_code);
        }

        dto.setTransType(type);
    }

    public String generateCode(RequestContext context, DoHeaderDTO dto) {
        return supportService.generateCode(context, ApplicationConstants.EntityType.do_header);
    }

    private Map<String, ItemDTO> loadItems(RequestContext context, List<DoTransactionDTO> DTOs) {
        Set<String> itemCodes = DTOs.stream()
                .map(DoTransactionDTO::getItemCode)
                .collect(Collectors.toSet());

        Map<String, ItemDTO> itemByMap = mdItemCatalog.itemsWithDetailsByCodes(context, itemCodes);
        if (ObjectUtils.isEmpty(itemByMap)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_found_item_code);
        }
        return itemByMap;
    }

    private WarehouseDTO loadWarehouse(RequestContext context) {
        return Optional.ofNullable(
                        mdStorageCatalog.warehousesByCodes(context, Set.of(ODOO.WAREHOUSE.getValue()))
                                .get(ODOO.WAREHOUSE.getValue())
                )
                .orElseThrow(() -> new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_found_warehouse));
    }

    private SiteDTO loadSite(RequestContext context) {
        return Optional.ofNullable(
                        mdStorageCatalog.sitesByCodes(context, Set.of(ODOO.SITE.getValue()))
                                .get(ODOO.SITE.getValue())
                )
                .orElseThrow(() -> new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_found_site));
    }

    private SoGroup loadSaleGroup(RequestContext context) {
        return soGroupRepo.findByCompanyIdAndCode(context.getCompanyId(), ODOO.SALE_GROUP_GJB.getValue()).orElse(null);
    }

    private SaleOrg loadSaleOrg(RequestContext context) {
        return saleOrgRepo.findByCompanyIdAndCode(context.getCompanyId(), ODOO.SALE_ORG_JB.getValue()).orElse(null);
    }

    private DoTransaction buildTransaction(
            RequestContext context,
            DoHeader header,
            DoTransactionDTO dto,
            SiteDTO site,
            WarehouseDTO warehouse,
            Map<String, ItemDTO> itemByCode,
            Map<String, ItemWarehouseDTO> itemWarehouseDTOMap,
            Map<String, BigDecimal> checkExceedItemWarehouse
    ) {
        DoTransaction transaction = DoTransaction.createByOdoo(context, header, dto);

        if (ObjectUtils.isEmpty(transaction.getUnit())) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.do_transaction_not_blank_unit
            );
        }

        String itemCode = dto.getItemCode() == null ? null : dto.getItemCode().trim();
        ItemDTO itemDTO = itemCode == null ? null : itemByCode.get(itemCode);
        if (ObjectUtils.isEmpty(itemDTO)) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.do_transaction_not_found_item_code
            );
        }

        // Don vi tinh
        Set<String> units = new HashSet<>();
        units.add(itemDTO.getUnit());

        List<ItemExchangeDTO> exchanges = itemDTO.getExchanges();
        if (ObjectUtils.isNotEmpty(exchanges)) {
            exchanges.forEach(e -> {
                units.add(e.getFromUnit());
                units.add(e.getToUnit());
            });
        }
        if (!units.contains(transaction.getUnit())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.do_transaction_not_found_unit);
        }

        transaction.setItemId(itemDTO.getId());
        transaction.setItemName(itemDTO.getName());
        transaction.setWarehouseId(warehouse.getId());
        transaction.setSiteId(site.getId());

        // Check ton kho
        checkItemWarehouseQuantity(header, dto, checkExceedItemWarehouse, itemWarehouseDTOMap);

        return transaction;
    }

    private void checkItemWarehouseQuantity(
            DoHeader header,
            DoTransactionDTO transaction,
            Map<String, BigDecimal> checkExceedItemWarehouse,
            Map<String, ItemWarehouseDTO> itemWarehouseDTOMap
    ) {
        // Neu tra hang khong can check ton kho
        if (ODOO.RETURN.getValue().equalsIgnoreCase(header.getType())) {
            return;
        }
        // Build key ton kho
        String itemWarehouseKey = StringUtils.buildMultiKey(
                transaction.getUnit(),
                transaction.getItemCode(),
                transaction.getSiteCode(),
                transaction.getWarehouseCode()
        );

        // Cong don so luong theo key
        BigDecimal totalQuantity = checkExceedItemWarehouse.merge(
                itemWarehouseKey,
                transaction.getQuantity(),
                BigDecimal::add
        );

        // Lay ton kho
        ItemWarehouseDTO itemWarehouseDTO = itemWarehouseDTOMap.get(itemWarehouseKey);
        if (itemWarehouseDTO == null) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.do_transaction_not_found_item_warehouse
            );
        }

        // Check vuot ton
        if (totalQuantity.compareTo(itemWarehouseDTO.getAvailable()) > 0) {
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.do_transaction_check_value_quantity_exceed_item_warehouse
            );
        }
    }

    private DoHeaderDTO buildResult(DoHeader header, List<DoTransaction> transactions) {
        DoHeaderDTO result = MapperUtils.copy(header, new DoHeaderDTO());
        result.setTransactions(
                transactions.stream()
                        .map(t -> MapperUtils.copy(t, new DoTransactionDTO()))
                        .toList()
        );
        return result;
    }

    @Override
    protected String getSourceType() {
        return BusinessType.SO.getValue();
    }

    @Override
    protected String getTargetType() {
        return BusinessType.DO.getValue();
    }

    @Override
    protected List<SoTransactionDTO> loadSourceTransactions(RequestContext context, Set<Long> refIds) {
        return soTransactionRepo
                .getByIds(context.getCompanyId(), refIds)
                .toList();
    }

    @Override
    protected List<DoTransactionDTO> loadTargetTransactions(RequestContext context, Long targetId) {
        return doTransactionRepo
                .getDoTransactionDTOsBy(context.getCompanyId(), targetId, Set.of(-1L))
                .toList();
    }

}