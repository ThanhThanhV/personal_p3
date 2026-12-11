package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.QuantitySummaryDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.scm_so.sdk.api.SharedSoHeaderAPI;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.projection.SoHeaderProjection;
import com.xdp.so.dto.projection.TaskCountResponse;
import com.xdp.so.dto.request.SoRequest;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.dto.response.SoForJobfileDto;
import com.xdp.so.dto.response.SoResponse;
import com.xdp.so.dto.search.SoForJobfileSearch;
import com.xdp.so.dto.search.BasicSearch;
import com.xdp.so.dto.search.SoHeaderSearch;
import com.xdp.so.dto.search.SoTransactionSearch;
import com.xdp.so.factory.SoHeaderExtensionFactory;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.model.SoGroup;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.provider.ISoHeaderExtension;
import com.xdp.so.repository.SoGroupRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.base.IBaseHeaderService;
import com.xdp.so.service.support.EntityReferenceResolver;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.dto.response.CreditCheckResult;
import com.xdp.so.intergration.CreditLimitException;
import com.xdp.so.intergration.SoInventoryReservationClient;
import com.xdp.so.service.support.SoReservationValidator;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.ItemType;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import com.xdp.so.utils.StringUtils;
import com.xdp.so.utils.ValidateUtils;
import com.xdp.workflow.sdk.service.WorkflowService;
import io.vertx.core.json.JsonObject;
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
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.STATUS_APPROVED;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SoHeaderService implements IBaseHeaderService<SoHeaderDTO, SoHeaderSearch> {

    final SoHeaderRepo soHeaderRepo;
    final SoGroupRepo soGroupRepo;
    final SoTransactionRepo soTransactionRepo;

    final SupportService supportService;
    final WorkflowService workflowService;
    final SoHeaderExtensionFactory soHeaderExtensionFactory;

    final SharedItemWarehouseAPI sharedItemWarehouseAPI;
    final SoInventoryReservationClient inventoryReservations;
    final SoReservationValidator reservationValidator;
    final SharedSoHeaderAPI sharedSoHeaderAPI;

    final MdItemCatalog mdItemCatalog;
    final CreditLimitCheckService creditLimitCheckService;
    final SoDeliveryInfoService soDeliveryInfoService;
    final EntityReferenceResolver entityReferenceResolver;

    private SoTransactionExtensionFactory getSoTransactionExtensionFactory() {
        return StaticContextAccessor.getBean(SoTransactionExtensionFactory.class);
    }

    private TransactionProcessor getTransactionProcessor() {
        return StaticContextAccessor.getBean(TransactionProcessor.class);
    }

    private DoTransactionService getDoTransactionService() {
        return StaticContextAccessor.getBean(DoTransactionService.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoHeaderDTO> getList(RequestContext context, SoHeaderSearch search) {
        try (Stream<SoHeaderDTO> stream = soHeaderRepo.getList(context.getCompanyId(), search.getKeyword(), search.getStatus())) {
            return stream.toList();
        }
    }

    @Override
    public List<SoHeaderDTO> export(RequestContext context, SoHeaderSearch search) {
        final Long cid = context.getCompanyId();
        final String uid = context.getRequester();

        List<SoHeaderDTO> headers;
        Set<Long> headerIds = search.getIds();

        if (ObjectUtils.isNotEmpty(headerIds)) {
            try (Stream<SoHeaderDTO> stream = soHeaderRepo.getByIds(cid, headerIds)) {
                headers = stream.toList();
            }
        } else {
            if (search.getStatusWork() == -1) {
                try (Stream<SoHeaderDTO> stream = soHeaderRepo.listAll(
                        cid, uid,
                        search.getKeyword(),
                        search.getTransCodes(),
                        search.getFromDate(),
                        search.getToDate(),
                        search.getFromShippingDate(),
                        search.getToShippingDate(),
                        search.getFromTotalAmount(),
                        search.getToTotalAmount(),
                        search.getCreators(),
                        search.getStatuses()
                )) {
                    headers = stream.toList();
                }
            } else {
                try (Stream<SoHeaderDTO> stream = soHeaderRepo.listWithTask(
                        cid, uid,
                        search.getKeyword(),
                        search.getTransCodes(),
                        search.getFromDate(),
                        search.getToDate(),
                        search.getFromShippingDate(),
                        search.getToShippingDate(),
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
                    .map(SoHeaderDTO::getId)
                    .collect(Collectors.toSet());
        }

        if (ObjectUtils.isEmpty(headerIds)) {
            return headers;
        }

        // Lay transaction theo headerId
        Map<Long, List<SoTransactionDTO>> transactionByHeaderId =
                soTransactionRepo
                        .getByIds(cid, headerIds)
                        .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId));

        // Gan transaction vao header
        headers.forEach(h -> h.setTransactions(transactionByHeaderId.getOrDefault(h.getId(), Collections.emptyList())));
        return headers;
    }

    @Override
    @Transactional(readOnly = true)
    public SoHeaderDTO getById(RequestContext context, Long id) {
        SoHeaderDTO dto = soHeaderRepo.getById(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(SoHeaderDTO.class, id));
        dto.buildConfigWorkflow();
        ISoHeaderExtension ext = soHeaderExtensionFactory.get(context.getCompanyId());
        dto.getExtData().putAll(ext.loadExtraFields(context, dto.getId()));
        dto.setDeliveryInfo(soDeliveryInfoService.getBySoHeaderId(context, dto.getId()));
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public SoHeaderDTO getByCode(RequestContext context, String code) {
        SoHeaderDTO dto = soHeaderRepo.getByCode(context.getCompanyId(), code)
                .orElseThrow(() -> new EntityNotFoundException(SoHeaderDTO.class, code));
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), code, -1)) {
            dto.setTransactions(stream.toList());
        }
        if (ObjectUtils.isNotEmpty(dto.getTransactions())) {
            entityReferenceResolver.fillCodesAndNames(context, dto.getTransactions());
        }
        return dto;
    }

    @Override
    public TaskCountResponse countTask(RequestContext context) {
        return soHeaderRepo.countTaskSummary(context.getCompanyId(), context.getRequester());
    }

    @Transactional(readOnly = true)
    public Page<SoHeaderDTO> search(RequestContext context, SoHeaderSearch search, Pageable pageable) {
        if (search.getStatusWork() == -1) {
            return soHeaderRepo.searchAll(
                    context.getCompanyId(),
                    context.getRequester(),
                    search.getKeyword(),
                    search.getTransCodes(),
                    search.getTypes(),
                    search.getCustomerCodes(),
                    search.getFromDate(),
                    search.getToDate(),
                    search.getFromShippingDate(),
                    search.getToShippingDate(),
                    search.getFromTotalAmount(),
                    search.getToTotalAmount(),
                    search.getCreators(),
                    search.getStatuses(),
                    pageable
            );
        }
        return soHeaderRepo.searchWithTask(
                context.getCompanyId(),
                context.getRequester(),
                search.getKeyword(),
                search.getTransCodes(),
                search.getTypes(),
                search.getCustomerCodes(),
                search.getFromDate(),
                search.getToDate(),
                search.getFromShippingDate(),
                search.getToShippingDate(),
                search.getFromTotalAmount(),
                search.getToTotalAmount(),
                search.getCreators(),
                search.getStatuses(),
                search.getStatusWork(),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public List<SoHeaderDTO> searchWithDetails(RequestContext context, SoHeaderSearch search) {
        if (search.getStatus() != null && search.getStatus() != -1) {
            search.setStatuses(Set.of(search.getStatus()));
        }

        List<SoHeaderDTO> headers = soHeaderRepo.searchAll(
                context.getCompanyId(),
                search.getKeyword(),
                search.getFromDate(),
                search.getToDate(),
                search.getFromShippingDate(),
                search.getToShippingDate(),
                search.getStatuses());

        Set<Long> headerIds = headers.stream()
                .map(SoHeaderDTO::getId)
                .collect(Collectors.toSet());

        // Lấy transactions theo danh sách headerIds
        Map<Long, List<SoTransactionDTO>> transactionByHeaderId = soTransactionRepo
                .getByHeaderIds(context.getCompanyId(), headerIds)
                .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId));

        // Gán transactions vào từng header
        headers.forEach(h -> h.setTransactions(transactionByHeaderId.getOrDefault(h.getId(), Collections.emptyList())));

        return headers;
    }

    @Transactional(readOnly = true)
    public Page<SoHeaderDTO> searchPageWithDetails(RequestContext context, SoHeaderSearch search, Pageable pageable) {
        if (search.getStatus() != null && search.getStatus() != -1) {
            search.setStatuses(Set.of(search.getStatus()));
        }

        Page<SoHeaderDTO> headers = soHeaderRepo.searchPageAll(
                context.getCompanyId(),
                search.getKeyword(),
                search.getFromDate(),
                search.getToDate(),
                search.getFromShippingDate(),
                search.getToShippingDate(),
                search.getStatuses(),
                pageable);
        if(headers == null || headers.getContent().isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }
        List<SoHeaderDTO> soHeaders = headers.getContent();
        Set<Long> headerIds = soHeaders.stream()
                .map(SoHeaderDTO::getId)
                .collect(Collectors.toSet());

        // Lấy transactions theo danh sách headerIds
        Map<Long, List<SoTransactionDTO>> transactionByHeaderId = soTransactionRepo
                .getByHeaderIds(context.getCompanyId(), headerIds)
                .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId));

        // Gán transactions vào từng header
        soHeaders.forEach(h -> h.setTransactions(transactionByHeaderId.getOrDefault(h.getId(), Collections.emptyList())));

        return new PageImpl<>(soHeaders, pageable, headers.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<SoHeaderProjection> searchForRef(
            RequestContext context,
            String keyword,
            String customerCode,
            boolean remainingStock,
            Pageable pageable
    ) {
        keyword = Optional.ofNullable(keyword).orElse("#");

        return soHeaderRepo.searchForRef(
                context.getCompanyId(),
                context.getRequester(),
                keyword,
                customerCode,
                remainingStock,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<SoHeaderDTO> searchBy(RequestContext context, SoTransactionSearch search, Pageable pageable) {
        Integer status = ObjectUtils.isEmpty(search.getStatus()) || search.getStatus() == -1
                ? ApplicationConstants.STATUS_APPROVED
                : search.getStatus();

        Long itemId = search.getItemId();
        String searchItemCode = search.getItemCode() == null ? null : search.getItemCode().trim();
        if (itemId == null && StringUtils.isNotEmpty(searchItemCode) && !searchItemCode.equals("#")) {
            Map<String, ItemDTO> map = mdItemCatalog.itemsByCodes(context, Set.of(searchItemCode));
            ItemDTO i = map.get(searchItemCode);
            if (i != null) itemId = i.getId();
        }

        Page<SoTransactionDTO> page = soTransactionRepo.searchBy(
                context.getCompanyId(),
                search.getKeyword(),
                itemId,
                status,
                pageable
        );

        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        // Group item theo soHeaderId
        Map<Long, List<SoTransactionDTO>> transactionsByHeaderId = page.getContent().stream()
                .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId));

        // Lay header va build map
        Map<Long, SoHeaderDTO> headerMap = getByIds(context, transactionsByHeaderId.keySet()).stream()
                .collect(Collectors.toMap(SoHeaderDTO::getId, Function.identity()));

        // Ghep header + items, giu nguyen thu theo goc
        List<SoHeaderDTO> results = transactionsByHeaderId.keySet().stream()
                .map(headerId -> {
                    SoHeaderDTO header = headerMap.get(headerId);
                    if (ObjectUtils.isNotEmpty(header)) {
                        header.setTransactions(transactionsByHeaderId.getOrDefault(headerId, List.of()));
                    }
                    return header;
                })
                .filter(Objects::nonNull)
                .toList();

        return new PageImpl<>(results, pageable, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Stream<SoTransactionDTO> getListBy(RequestContext context, SoHeaderSearch search) {
        Set<String> customerCodes = ObjectUtils.isEmpty(search.getCustomerCodes()) ? Set.of("#") : search.getCustomerCodes();
        Set<String> soHeaderCodes = ObjectUtils.isEmpty(search.getSoHeaderCodes()) ? Set.of("#") : search.getSoHeaderCodes();

        return soTransactionRepo.getListBy(
                context.getCompanyId(),
                customerCodes,
                soHeaderCodes,
                search.getFromShippingDate(),
                search.getToShippingDate(),
                STATUS_APPROVED
        );
    }

    @Transactional(readOnly = true)
    public List<SoHeaderDTO> getListByForInvoice(RequestContext context, SoHeaderSearch search) {
        List<SoTransactionDTO> list;
        try (Stream<SoTransactionDTO> stream = getListBy(context, search)) {
            list = stream.toList();
        }

        if (list.isEmpty()) {
            return Collections.emptyList();
        }

        // Gom nhom theo headerId
        Map<Long, List<SoTransactionDTO>> grouped = list
                .stream()
                .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId, LinkedHashMap::new, Collectors.toList()));

        try (Stream<SoHeaderDTO> stream = soHeaderRepo.getByIds(context.getCompanyId(), grouped.keySet())) {
            return stream.peek(header -> {
                List<SoTransactionDTO> transactions = grouped.getOrDefault(header.getId(), Collections.emptyList());
                header.setTransactions(transactions);
            }).toList();
        }
    }

    @Transactional(readOnly = true)
    public List<SoHeaderDTO> getListByForProd(RequestContext context, SoHeaderSearch search) {
        Set<String> customerCodes = ObjectUtils.isEmpty(search.getCustomerCodes()) ? Set.of("#") : search.getCustomerCodes();
        Set<String> soHeaderCodes = ObjectUtils.isEmpty(search.getSoHeaderCodes()) ? Set.of("#") : search.getSoHeaderCodes();

        Map<String, Object> filterConfig = Map.of("prodRequest.sync", false);

        Predicate<SoTransactionDTO> filter = byData(filterConfig);

        try (Stream<SoTransactionDTO> stream =
                     soTransactionRepo.getListForProd(
                             context.getCompanyId(),
                             customerCodes,
                             soHeaderCodes,
                             search.getFromShippingDate(),
                             search.getToShippingDate(),
                             STATUS_APPROVED
                     )) {

            List<SoTransactionDTO> filteredList = stream
                    .filter(filter)
                    .toList();

            if (ObjectUtils.isEmpty(filteredList)) {
                return Collections.emptyList();
            }

            // Bind du lieu
            Set<String> ignoreItemTypes = Set.of(ItemType.semi_finished.getValue(), ItemType.finished_goods.getValue());
            List<SoTransactionDTO> filterList = processBindData(context, filteredList, ignoreItemTypes);

            // Gom nhom theo poHeaderCode
            Map<Long, List<SoTransactionDTO>> grouped = filterList.stream()
                    .collect(Collectors.groupingBy(
                            SoTransactionDTO::getHeaderId,
                            LinkedHashMap::new,
                            Collectors.toList()
                    ));

            try (Stream<SoHeaderDTO> headerStream = soHeaderRepo.getByIdsForProd(context.getCompanyId(), grouped.keySet(), STATUS_APPROVED)) {
                return headerStream.peek(header -> {
                    List<SoTransactionDTO> transactions = grouped.getOrDefault(header.getId(), Collections.emptyList());
                    header.setTransactions(transactions);
                }).toList();
            }
        }
    }

    @Transactional
    public SoHeader create(RequestContext context, SoHeaderDTO dto) {
        dto.setCode(generateCode(context, dto));
        // Validate du lieu
        validate(dto);
        // Validate du lieu TransType
        // validateAndBindTransactionType(context, dto);
        SoHeader entity = SoHeader.create(context, dto);
        SoHeader saved = soHeaderRepo.save(entity);
        // KHÔNG push SAP ở create() — theo BA v0.1-12: chỉ push khi SO status=APPROVED sau workflow.
        // Push moved to finishRequest() khi workflow engine callback với status=APPROVED.
        return saved;
    }

    @Transactional
    public SoHeader update(RequestContext context, Long id, SoHeaderDTO dto) {
        SoHeader entity = findById(context, id);
        validate(dto, entity);
        entity.update(context, dto);

        Object policyObj = dto.getConfigs() != null ? dto.getConfigs().get("policy") : (entity.getConfigs() != null ? entity.getConfigs().get("policy") : null);
        boolean isHoldStock = Boolean.TRUE.equals(dto.getIsKeepStock())
                || (entity != null && Boolean.TRUE.equals(entity.getIsKeepStock()))
                || "AUTO".equalsIgnoreCase(policyObj != null ? policyObj.toString() : null);
        if (isHoldStock) {
            List<SoTransactionDTO> existingTxns;
            try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), id)) {
                existingTxns = stream.toList();
            }
            if (ObjectUtils.isNotEmpty(existingTxns)) {
                entityReferenceResolver.fillCodesAndNames(context, existingTxns);
                ISoTransactionExtension transExt = getSoTransactionExtensionFactory().get(context.getCompanyId());
                SoHeaderDTO headerDto = getById(context, id);
                headerDto.setConfigs(dto.getConfigs());
                transExt.checkWarehouseStock(context, headerDto, existingTxns, true, new HashMap<>());
            }
        }

        SoHeader saved = soHeaderRepo.save(entity);
        // KHÔNG push SAP ở update() — theo BA v0.1-12: chỉ push khi APPROVED. Push moved to finishRequest().
        return saved;
    }

    /**
     * Build DTO enriched với *Code (lookup CORE MDM) cho SAP push (Ticket #19). SI consume endpoint
     * {@code GET /so-header/sap-push-dto/{id}} thay vì JOIN cross-schema.
     */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> findForSapPush(RequestContext context, Long id) {
        SoHeader header = findById(context, id);
        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
        om.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> dto = om.convertValue(header, java.util.Map.class);
        SapPushLookupService lookup = StaticContextAccessor.getBean(SapPushLookupService.class);
        Long cid = context.getCompanyId();
        String uid = context.getRequester();
        dto.put("saleOrgCode", lookup.lookupSaleOrgCode(cid, uid, header.getSaleOrgId()));
        dto.put("saleGroupCode", lookup.lookupSalesGroupCode(cid, uid, header.getSaleGroupId()));
        dto.put("saleOfficeCode", lookup.lookupSalesOfficeCode(cid, uid, header.getSaleOfficeId()));
        dto.put("distributionChannelCode", lookup.lookupDistributionChannelCode(cid, uid, header.getDistributionChannelId()));
        dto.put("divisionCode", lookup.lookupDivisionCode(cid, uid, header.getDivisionId()));
        dto.put("paymentTermCode", lookup.lookupTermCode(cid, uid, header.getPaymentTermId()));
        // Items
        List<Map<String, Object>> itemDtos;
        try (Stream<SoTransaction> stream = soTransactionRepo.findByCompanyIdAndHeaderId(cid, id)) {
            itemDtos = stream.<Map<String, Object>>map(it -> {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = om.convertValue(it, Map.class);
                return m;
            }).toList();
        }
        dto.put("items", itemDtos);
        return dto;
    }

    /**
     * Publish event Kafka topic {@code scm-so-service-sap-so-sync} cho sap-integration-service consume
     * → push SAP CREATE_SALES_ORDER (Ticket #19). Fire-and-forget; lỗi không break SO save.
     */
    private void sendToSapKafka(SoHeader entity, String action, String uid) {
        try {
            com.xdp.kafka.dto.EventRequest<java.util.HashMap<String, Object>> req = new com.xdp.kafka.dto.EventRequest<>();
            java.util.HashMap<String, Object> payload = new java.util.HashMap<>();
            payload.put("action", action);
            payload.put("soId", entity.getId());
            payload.put("soCode", entity.getCode());
            payload.put("sapSoDoc", entity.getSapSoDoc());
            payload.put("uid", uid);
            req.setPayload(payload);
            req.setCompanyId(entity.getCompanyId());
            req.setEvent("sap-so-changed");
            StaticContextAccessor.getBean(com.xdp.kafka.service.EventPublish.class)
                    .publish("scm-so-service-sap-so-sync", entity.getCompanyId(), req);
            log.info("sap-so-changed {} published cid={} soId={} soCode={}",
                    action, entity.getCompanyId(), entity.getId(), entity.getCode());
        } catch (Exception ex) {
            log.error("Failed publish sap-so-changed soId={}: {}", entity.getId(), ex.getMessage(), ex);
        }
    }

    /**
     * #7 — Duyệt SO + đẩy SAP NGAY (luồng tạo SO từ BID có bật đồng bộ, #7.3): set APPROVED + publish CREATE,
     * bỏ qua workflow (finishRequest). sapSoDoc null → CREATE, ngược lại UPDATE.
     */
    @Transactional
    public void approveAndSyncToSap(RequestContext context, Long soId) {
        SoHeader entity = soHeaderRepo.findByCompanyIdAndId(context.getCompanyId(), soId)
                .orElseThrow(() -> new EntityNotFoundException(SoHeader.class, soId));
        entity.setStatus(STATUS_APPROVED);
        entity.setUpdateBy(context.getRequester());
        SoHeader saved = soHeaderRepo.save(entity);
        String action = StringUtils.isBlank(saved.getSapSoDoc()) ? "CREATE" : "UPDATE";
        sendToSapKafka(saved, action, context.getRequester());
    }

    @Transactional(readOnly = true)
    public SoResponse validatePreflight(RequestContext context, SoRequest request) {
        if (ObjectUtils.isEmpty(request) || ObjectUtils.isEmpty(request.getHeader())) {
            throw new BusinessException(ValidationCode.request_required);
        }

        SoHeaderDTO dto = request.getHeader();
        if (StringUtils.isNotBlank(request.getSourceSystem()) && StringUtils.isBlank(dto.getSourceSystem())) {
            dto.setSourceSystem(request.getSourceSystem());
        }

        if (dto.getCustomerId() != null) {
            CreditCheckResult creditResult = creditLimitCheckService.check(
                    context, dto.getCustomerId(), dto.getCustomerCode(),
                    dto.getTotalAmountAfterTax(), dto.getCurrency());
            if (creditResult.getStatus() == CreditCheckResult.Status.BLOCK) {
                throw new CreditLimitException(creditResult);
            }
            if (creditResult.getStatus() == CreditCheckResult.Status.WARNING
                    && !request.isConfirmCreditOverLimit()) {
                return new SoResponse().buildCreditWarning(creditResult);
            }
        }

        ISoHeaderExtension ext = soHeaderExtensionFactory.get(context.getCompanyId());
        ext.validate(context, dto, dto.getExtData());
        validate(dto);
        validateSaleGroupMembership(context, dto);

        Map<Long, List<InfoMessageDTO>> infoMessages = Collections.emptyMap();
        if (request.getItem() != null && ObjectUtils.isNotEmpty(request.getItem().getTransactions())) {
            // Preflight luôn trả lỗi theo dòng, dù caller không gửi showError.
            request.getItem().setShowError(true);
            infoMessages = getTransactionProcessor().processValidate(
                    context, ApplicationConstants.BusinessType.SO.getValue(), dto, request.getItem());
        }
        return new SoResponse().buildInfoResponse(dto, infoMessages);
    }

    @Transactional
    public SoResponse createV2(RequestContext context, SoRequest request) {
        if (ObjectUtils.isEmpty(request) || ObjectUtils.isEmpty(request.getHeader())) {
            throw new BusinessException(ValidationCode.request_required);
        }

        SoHeaderDTO dto = request.getHeader();
        if (StringUtils.isNotBlank(request.getSourceSystem()) && StringUtils.isBlank(dto.getSourceSystem())) {
            dto.setSourceSystem(request.getSourceSystem());
        }
        dto.init(context);
        dto.setCode(generateCode(context, dto));

        // FR-013: kiểm tra hạn mức tín dụng KH trước khi lưu SO
        if (dto.getCustomerId() != null) {
            CreditCheckResult creditResult = creditLimitCheckService.check(
                    context, dto.getCustomerId(), dto.getCustomerCode(),
                    dto.getTotalAmountAfterTax(), dto.getCurrency());
            if (creditResult.getStatus() == CreditCheckResult.Status.BLOCK) {
                throw new CreditLimitException(creditResult);
            }
            if (creditResult.getStatus() == CreditCheckResult.Status.WARNING
                    && !request.isConfirmCreditOverLimit()) {
                return new SoResponse().buildCreditWarning(creditResult);
            }
        }

        ISoHeaderExtension ext = soHeaderExtensionFactory.get(context.getCompanyId());
        ext.validate(context, dto, dto.getExtData());

        validate(dto);
        validateSaleGroupMembership(context, dto);
        ext.afterSave(context, dto, dto.getExtData());

        Map<Long, List<InfoMessageDTO>> infoMessages = getTransactionProcessor().process(
                context,
                ApplicationConstants.BusinessType.SO.getValue(),
                dto,
                request.getItem()
        );

        dto.getExtData().putAll(ext.loadExtraFields(context, dto.getId()));
        dto.setDeliveryInfo(soDeliveryInfoService.save(context, dto.getId(), dto.getDeliveryInfo()));

        return new SoResponse().buildInfoResponse(dto, infoMessages);
    }

    @Transactional
    public SoResponse updateV2(RequestContext context, Long id, SoRequest request) {
        if (ObjectUtils.isEmpty(request) || ObjectUtils.isEmpty(request.getHeader())) {
            throw new BusinessException(ValidationCode.request_required);
        }

        SoHeaderDTO exists = getById(context, id);
        SoHeaderDTO dto = request.getHeader();

        // FR-013: credit check khi update SO
        Long customerId = dto.getCustomerId();
        String customerCode = dto.getCustomerCode() != null ? dto.getCustomerCode() : exists.getCustomerCode();
        BigDecimal newTotal = dto.getTotalAmountAfterTax();
        String currency = dto.getCurrency() != null ? dto.getCurrency() : exists.getCurrency();
        if (customerId != null && newTotal != null) {
            // excludeId=id: loại chính SO đang update ra khỏi tổng pending (OD-003),
            // vì nó vẫn ở status PENDING nhưng không nên tự trừ vào hạn mức của chính nó.
            CreditCheckResult creditResult = creditLimitCheckService.check(
                    context, customerId, customerCode, newTotal, currency, id);
            if (creditResult.getStatus() == CreditCheckResult.Status.BLOCK) {
                throw new CreditLimitException(creditResult);
            }
            if (creditResult.getStatus() == CreditCheckResult.Status.WARNING
                    && !request.isConfirmCreditOverLimit()) {
                return new SoResponse().buildCreditWarning(creditResult);
            }
        }

        ISoHeaderExtension ext = soHeaderExtensionFactory.get(context.getCompanyId());
        // validate extension theo header ĐANG lưu (dto), không phải bản cũ (exists) — để required-by-type
        // (Stavian) soi đúng giá trị mới; Core validate là no-op nên không ảnh hưởng.
        ext.validate(context, dto, dto.getExtData());

        validate(dto, exists);
        validateSaleGroupMembership(context, dto);
        exists.update(context, dto);
        ext.afterSave(context, exists, dto.getExtData());

        if (request.getItem() == null || (ObjectUtils.isEmpty(request.getItem().getTransactions()) && ObjectUtils.isEmpty(request.getItem().getDeleteIds()))) {
            // Header-only update: neu policy la AUTO hoac co bat kiem ton, kiem tra ton cac dong hien co cua SO
            List<SoTransactionDTO> existingTxns;
            try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), id)) {
                existingTxns = stream.toList();
            }
            if (ObjectUtils.isNotEmpty(existingTxns)) {
                entityReferenceResolver.fillCodesAndNames(context, existingTxns);
                ISoTransactionExtension transExt = getSoTransactionExtensionFactory().get(context.getCompanyId());
                Map<Long, List<InfoMessageDTO>> stockMessages = new HashMap<>();
                transExt.checkWarehouseStock(context, exists, existingTxns, true, stockMessages);
            }
        }

        Map<Long, List<InfoMessageDTO>> infoMessages = getTransactionProcessor().process(
                context,
                ApplicationConstants.BusinessType.SO.getValue(),
                exists,
                request.getItem()
        );

        exists.getExtData().putAll(ext.loadExtraFields(context, exists.getId()));
        exists.setDeliveryInfo(soDeliveryInfoService.save(context, exists.getId(), dto.getDeliveryInfo()));

        return new SoResponse().buildInfoResponse(exists, infoMessages);
    }

    @Transactional
    public SoHeader changeStatus(RequestContext context, Long id, Integer status) {
        SoHeader entity = findById(context, id);
        entity.changeStatus(context, status);
        return soHeaderRepo.save(entity);
    }

    @Transactional(readOnly = true)
    public SoHeader findById(RequestContext context, Long id) {
        return soHeaderRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(SoHeader.class, id));
    }

    @Transactional(readOnly = true)
    public List<SoHeaderDTO> getByIds(RequestContext context, Set<Long> ids) {
        try (Stream<SoHeaderDTO> stream = soHeaderRepo.getByIds(context.getCompanyId(), ids)) {
            return stream.toList();
        }
    }

    /**
     * Giữ thuộc SO, không thuộc DO. Chỉ AUTO enrich mã một batch trước khi gọi Kho; NONE/MANUAL không gọi Kho.
     * AUTO không gửi ID master thay mã liên service; thiếu mã hoặc Kho từ chối phải dừng gửi/hủy duyệt SO.
     */
    @Transactional
    public void processSoTransactionWithWarehouse(
            RequestContext context,
            SoHeader entity,
            List<SoTransactionDTO> DTOs,
            boolean cancel
    ) {
        if (ObjectUtils.isEmpty(DTOs) || ObjectUtils.isEmpty(entity) || !Boolean.TRUE.equals(entity.getIsKeepStock())) {
            return;
        }

        SoReservationValidator.Plan plan = reservationValidator.prepare(context, entity, DTOs, cancel);
        processPreparedSoReservation(context, entity, plan, cancel);
    }

    private void processPreparedSoReservation(RequestContext context, SoHeader entity,
                                              SoReservationValidator.Plan plan, boolean cancel) {
        if (!Boolean.TRUE.equals(entity.getIsKeepStock()) || !plan.isKeepStock()) {
            return;
        }
        if (cancel) {
            inventoryReservations.release(context, entity.getCode(), plan.lines());
        } else {
            inventoryReservations.reserve(context, entity.getCode(), plan.lines());
        }
    }

    @Transactional
    public SoHeader startRequest(RequestContext context, Long id) {
        // Lay Entity
        SoHeader entity = soHeaderRepo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(SoHeader.class, id));
        // Validate
        if (!Objects.equals(entity.getStatus(), ApplicationConstants.STATUS_NEW)
                && !Objects.equals(entity.getStatus(), ApplicationConstants.STATUS_RE_OPEN)) {
            throw new BusinessException(ValidationCode.so_submit_state_invalid, entity.getCode(), entity.getStatus());
        }

        // Giao dich
        List<SoTransactionDTO> soTransactionDTOs;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), id)) {
            soTransactionDTOs = stream.toList();
        }
        if (ObjectUtils.isEmpty(soTransactionDTOs)) {
            throw new BusinessException(ValidationCode.so_submit_lines_missing, entity.getCode());
        }

        // Kiểm dòng trước workflow; chỉ AUTO đọc master/kiểm tồn qua Kho. NONE/MANUAL đi độc lập với Kho.
        SoReservationValidator.Plan plan = reservationValidator.prepare(context, entity, soTransactionDTOs, false);

        // Gui Workflow (Co the fail)
        String entityName = StringUtils.toEntityName(SoHeader.class);

        boolean warehouseProcessed = false;

        // 1. Chỉ AUTO chờ Kho giữ thành công; NONE/MANUAL đi thẳng tới lưu PENDING trước workflow.
        try {
            processPreparedSoReservation(context, entity, plan, false);
            warehouseProcessed = true;

            entity.setStatus(ApplicationConstants.STATUS_PENDING);
            soHeaderRepo.save(entity);

        } catch (Exception ex) {
            rollbackWarehouse(context, entity, soTransactionDTOs, warehouseProcessed);

            log.error("---> Process Warehouse/Update Status FAILED: {}", ex.getMessage(), ex);
            if (ex instanceof BusinessException business) {
                throw business;
            }
            throw new BusinessException(ex);
        }

        // 2. Start workflow (chỉ gọi khi kho và lưu PENDING đã thành công)
        try {
            Map<String, Object> variables = MapUtils.processMapperData(JsonObject.mapFrom(entity).getMap());
            workflowService.startRequest(
                    context,
                    entity.getId(),
                    entityName,
                    ApplicationConstants.WorkflowRootType.SO.name(),
                    entity.getName(),
                    variables
            );
        } catch (Exception ex) {
            rollbackWarehouse(context, entity, soTransactionDTOs, warehouseProcessed);

            log.error("---> Start workflow FAILED: {}", ex.getMessage(), ex);
            throw new BusinessException(ex.getMessage());
        }

        return entity;
    }

    @Transactional
    public void rollbackWarehouse(
            RequestContext context,
            SoHeader entity,
            List<SoTransactionDTO> transactionDTOs,
            boolean warehouseProcessed
    ) {
        if (!warehouseProcessed) {
            return;
        }

        try {
            processSoTransactionWithWarehouse(context, entity, transactionDTOs, true);
        } catch (Exception rollbackEx) {
            log.error("---> Rollback warehouse FAILED: {}", rollbackEx.getMessage(), rollbackEx);
        }
    }

    private void rollbackWorkflow(
            RequestContext context,
            SoHeader entity,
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
                    ApplicationConstants.WorkflowRootType.SO.name()
            );
        } catch (Exception ex) {
            log.error("---> Rollback Workflow FAILED: {}", ex.getMessage(), ex);
        }
    }

    @Transactional
    public SoHeader cancelRequest(RequestContext context, Integer status, WorkflowRequest request) {
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);
        Integer processStatus = Optional.ofNullable(status).orElse(ApplicationConstants.STATUS_CANCELLED);

        // Validate trang thai
        ValidateUtils.validateStatusCancel(processStatus);

        SoHeader entity = soHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), rootId)
                .orElseThrow(() -> new EntityNotFoundException(SoHeader.class, rootId));

        if (Objects.equals(entity.getStatus(), ApplicationConstants.STATUS_NEW)) {
            entity.setStatus(processStatus);
            soHeaderRepo.save(entity);
            soHeaderExtensionFactory.get(context.getCompanyId()).afterCancel(context, entity.getId(), processStatus);
            return entity;
        }

        String entityName = StringUtils.toEntityName(SoHeader.class);
        workflowService.cancelRequest(context, entity.getId(), entityName, entity.getType());

        // Cap nhap du lieu
        entity.setStatus(processStatus);
        soHeaderRepo.save(entity);
        soHeaderExtensionFactory.get(context.getCompanyId()).afterCancel(context, entity.getId(), processStatus);

        // Giao dich
        List<SoTransactionDTO> DTOs;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), rootId)) {
            DTOs = stream.toList();
        }
        if (ObjectUtils.isNotEmpty(DTOs)) {
            // Xu ly ton kho
            processSoTransactionWithWarehouse(context, entity, DTOs, true);
        }

        return entity;
    }

    @Transactional
    public void finishRequest(RequestContext context, Integer status, WorkflowRequest request) {
        Long rootId = Optional.ofNullable(request.getRootId()).orElse(0L);

        if (Objects.equals(rootId, 0L)) {
            throw new BusinessException(ValidationCode.request_invalid);
        }

        SoHeader entity = soHeaderRepo
                .findByCompanyIdAndId(context.getCompanyId(), rootId)
                .orElseThrow(() -> new EntityNotFoundException(SoHeader.class, rootId));

        entity.setStatus(status);
        SoHeader saved = soHeaderRepo.save(entity);

        // Push SAP CHỈ khi workflow finish với status=APPROVED (theo BA v0.1-12 flow
        // "Tạo và phê duyệt SO trên CRM → Đồng bộ sang SAP"). CREATE nếu chưa có sap_so_doc, else UPDATE.
        if (Objects.equals(status, STATUS_APPROVED)) {
            String action = StringUtils.isBlank(saved.getSapSoDoc()) ? "CREATE" : "UPDATE";
            sendToSapKafka(saved, action, context.getRequester());
        }
    }

    private void validate(SoHeaderDTO dto) {
        validateRequired(dto.getTransCode(), dto.getSalesStyle(), dto.getCurrency(), dto.getExchangeRate());
    }

    private void validate(SoHeaderDTO dto, SoHeader entity) {
        validateRequired(dto.getTransCode(), dto.getSalesStyle(), dto.getCurrency(), dto.getExchangeRate());

        if (ObjectUtils.isNotEmpty(entity)) {
            if (!Objects.equals(dto.getCode(), entity.getCode())) {
                throw new BusinessException(ValidationCode.so_header_not_change_code);
            }
        }
    }

    private void validate(SoHeaderDTO dto, SoHeaderDTO exits) {
        validateRequired(dto.getTransCode(), dto.getSalesStyle(), dto.getCurrency(), dto.getExchangeRate());

        if (ObjectUtils.isNotEmpty(exits)) {
            if (!Objects.equals(dto.getCode(), exits.getCode())) {
                throw new BusinessException(ValidationCode.so_header_not_change_code);
            }
        }
    }

    private void validateRequired(Object transCode, Object salesStyle, Object currency, Object exchangeRate) {
        if (ObjectUtils.isEmpty(currency)) {
            throw new BusinessException(ValidationCode.so_header_not_blank_currency);
        }
        if (ObjectUtils.isEmpty(exchangeRate)) {
            throw new BusinessException(ValidationCode.so_header_not_blank_exchange_rate);
        }
    }

    private void validateSaleGroupMembership(RequestContext context, SoHeaderDTO dto) {
        Long saleGroupId = dto.getSaleGroupId();
        String responsibleId = dto.getResponsibleId();
        if (ObjectUtils.isEmpty(saleGroupId) || ObjectUtils.isEmpty(responsibleId)) {
            return;
        }
        SoGroup group = soGroupRepo.findByCompanyIdAndId(context.getCompanyId(), saleGroupId)
                .orElseThrow(() -> new BusinessException(ValidationCode.so_group_not_found));
        Map<String, List<String>> involves = group.getInvolves();
        boolean isMember = ObjectUtils.isNotEmpty(involves) && involves.values().stream()
                .anyMatch(users -> users != null && users.contains(responsibleId));
        if (!isMember) {
            throw new BusinessException(ValidationCode.so_header_responsible_not_in_sale_group);
        }
    }

    private boolean containsUser(List<String> users, String userId) {
        return users != null && users.contains(userId);
    }

    /*private void validateAndBindTransactionType(RequestContext context, SoHeaderDTO dto) {
        TransactionTypeDTO typeDTO = transactionTypeSharedService.getByCode(
                context.getCompanyId(),
                context.getRequester(),
                dto.getTransCode()
        );

        if (ObjectUtils.isEmpty(typeDTO)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_header_validate_not_found_transaction_type);
        }

        String type = typeDTO.getType();
        if (StringUtils.isBlank(type)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_header_validate_not_found_trans_code);
        }

        dto.setTransType(type);
    }*/

    /*private void validateHasTransaction(RequestContext context, Long headerId) {
        boolean exists = soTransactionRepo.findByCompanyIdAndHeaderId(context.getCompanyId(), headerId).findAny().isPresent();
        if (!exists) {
            throw new BusinessException(ApplicationConstants.ValidationCode.so_header_not_blank_transaction);
        }
    }*/

    public String generateCode(RequestContext context, SoHeaderDTO dto) {
        return supportService.generateCode(context, ApplicationConstants.EntityType.so_header);
    }

    @Transactional(readOnly = true)
    public List<SoHeaderDTO> getByCodes(RequestContext context, Set<String> codes) {
        List<SoHeaderDTO> soHeaderDTOS;
        try (Stream<SoHeaderDTO> stream = soHeaderRepo.getByCodes(context.getCompanyId(), new HashSet<>(codes))) {
            soHeaderDTOS = stream.toList();
        }
        Set<Long> headerIds = soHeaderDTOS.stream()
                .map(SoHeaderDTO::getId)
                .collect(Collectors.toSet());

        // Lấy transactions theo danh sách headerIds
        List<SoTransactionDTO> transactions;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getByHeaderIds(context.getCompanyId(), headerIds)) {
            transactions = stream.toList();
        }

        // Query transaction chỉ trả itemId, load item theo batch để map thêm itemCode
        Set<Long> itemIds = transactions.stream()
                .map(SoTransactionDTO::getItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, ItemDTO> itemById = itemIds.isEmpty()
                ? Collections.emptyMap()
                : mdItemCatalog.activeItemsByIds(context, itemIds);

        transactions.forEach(transaction -> {
            ItemDTO item = itemById.get(transaction.getItemId());
            if (item != null) {
                transaction.setItemCode(item.getCode());
            }
        });

        Map<Long, List<SoTransactionDTO>> transactionByHeaderId = transactions.stream()
                .collect(Collectors.groupingBy(SoTransactionDTO::getHeaderId));

        // Gán transactions vào từng header
        soHeaderDTOS.forEach(h -> h.setTransactions(transactionByHeaderId.getOrDefault(h.getId(), Collections.emptyList())));
        return soHeaderDTOS;
    }

    public List<SoTransactionDTO> processBindData(
            RequestContext context,
            List<SoTransactionDTO> list,
            Set<String> ignoreItemTypes
    ) {
        if (ObjectUtils.isEmpty(list)) {
            return Collections.emptyList();
        }

        Set<String> codes = new HashSet<>();
        Set<String> itemCodes = new HashSet<>();
        List<InfoExchangeDTO> exchangeRequests = new ArrayList<>();

        for (SoTransactionDTO dto : list) {
            if (dto.getItemCode() == null) {
                continue;
            }

            if (ObjectUtils.isNotEmpty(dto.getCode())) {
                codes.add(dto.getCode());
            }

            itemCodes.add(dto.getItemCode());
            exchangeRequests.add(InfoExchangeDTO.builder()
                    .siteCode(dto.getSiteCode())
                    .warehouseCode(dto.getWarehouseCode())
                    .itemCode(dto.getItemCode())
                    .build());
        }

        // Tim du lieu DO
        BasicSearch basicSearch = BasicSearch.builder()
                .refCodes(codes)
                .status(STATUS_APPROVED)
                .build();

        // Map du lieu
        Map<String, DoTransactionDTO> doTransactionDTOMap = getDoTransactionService().getByRefCodesAsMap(context, basicSearch);

        // Load items
        Map<String, ItemDTO> itemMap = ObjectUtils.isNotEmpty(itemCodes)
                ? mdItemCatalog.itemsWithDetailsByCodes(context, itemCodes)
                : new HashMap<>();

        // Load exchange info
        Map<String, List<InfoExchangeDTO>> exchangeMap =
                Optional.ofNullable(sharedItemWarehouseAPI.getInfoExchanges(context, exchangeRequests))
                        .orElse(Collections.emptyList())
                        .stream()
                        .collect(Collectors.groupingBy(e ->
                                StringUtils.buildMultiKey(e.getSiteCode(), e.getWarehouseCode(), e.getItemCode())
                        ));

        // Bind data
        List<SoTransactionDTO> result = new ArrayList<>(list.size());

        for (SoTransactionDTO dto : list) {
            String itemCode = dto.getItemCode() == null ? null : dto.getItemCode().trim();
            ItemDTO item = itemCode == null ? null : itemMap.get(itemCode);
            if (item == null) {
                continue;
            }

            // Ignore item type
            if (ObjectUtils.isNotEmpty(ignoreItemTypes) && !ignoreItemTypes.contains(item.getItemType())) {
                continue;
            }

            // Bind Item
            bindItemInfo(dto, item);

            String key = StringUtils.buildMultiKey(
                    dto.getSiteCode(),
                    dto.getWarehouseCode(),
                    dto.getItemCode()
            );

            List<InfoExchangeDTO> exchanges = exchangeMap.getOrDefault(key, Collections.emptyList());
            dto.setInfoExchanges(exchanges);

            InfoExchangeDTO exchange = exchanges.stream()
                    .filter(e -> Objects.equals(e.getUnit(), dto.getUnit()))
                    .findFirst()
                    .orElse(null);

            // Ton kho
            BigDecimal inventoryQty = Optional.ofNullable(exchange)
                    .map(InfoExchangeDTO::getAvailable)
                    .orElse(BigDecimal.ZERO);

            // Thong tin DO
            String doKey = StringUtils.buildMultiKey(dto.getHeaderCode(), dto.getCode());
            DoTransactionDTO doTrans = doTransactionDTOMap.get(doKey);
            BigDecimal exportQty = Optional.ofNullable(doTrans)
                    .map(DoTransactionDTO::getQuantitySummaryDTO)
                    .map(QuantitySummaryDTO::getQuantity)
                    .orElse(BigDecimal.ZERO);

            BigDecimal soQty = Optional.ofNullable(dto.getQuantity()).orElse(BigDecimal.ZERO);
            BigDecimal prodQty = soQty.subtract(inventoryQty).subtract(exportQty);

            Map<String, Object> qtyInfo = Map.of(
                    "soQuantity", soQty,
                    "inventoryQuantity", inventoryQty,
                    "exportQuantity", exportQty,
                    "prodQuantity", prodQty
            );
            dto.setQtyInfo(qtyInfo);

            // Tinh toan Rate
            BigDecimal rate = calculateRate(dto, exchange);
            dto.setRate(rate);
            dto.setBaseQuantity(dto.getQuantity().multiply(rate));

            result.add(dto);
        }

        return result;
    }

    private void bindItemInfo(SoTransactionDTO dto, ItemDTO item) {
        dto.setItemCode(item.getCode());
        dto.setItemName(item.getName());
        dto.setItemType(item.getItemType());

        if (dto.getUnitBase() == null) {
            dto.setUnitBase(item.getUnit());
        }
    }

    /*private double calculateRate(SoTransactionDTO dto, List<InfoExchangeDTO> exchanges) {
        if (Objects.equals(dto.getUnit(), dto.getUnitBase()) || ObjectUtils.isEmpty(exchanges)) {
            return 1.0;
        }

        return exchanges.stream()
                .filter(e -> Objects.equals(dto.getUnit(), e.getUnit()))
                .map(InfoExchangeDTO::getRate)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(1.0);
    }*/

    private BigDecimal calculateRate(SoTransactionDTO dto, InfoExchangeDTO exchange) {
        if (Objects.equals(dto.getUnit(), dto.getUnitBase())) {
            return BigDecimal.ONE;
        }

        return ObjectUtils.isNotEmpty(exchange) && ObjectUtils.isNotEmpty(exchange.getRate())
                ? exchange.getRate()
                : BigDecimal.ONE;
    }

    public Predicate<SoTransactionDTO> byData(Map<String, Object> conditions) {
        if (ObjectUtils.isEmpty(conditions)) {
            return dto -> true;
        }

        return dto -> {
            Map<String, Object> data = dto.getData();

            for (Map.Entry<String, Object> entry : conditions.entrySet()) {
                String path = entry.getKey();
                Object expected = entry.getValue();
                Object actual = StringUtils.getValue(data, path);

                if (Boolean.FALSE.equals(expected)) {
                    // null / missing / false  => OK
                    if (actual == null) {
                        continue;
                    }
                    if (actual instanceof Boolean && !((Boolean) actual)) {
                        continue;
                    }
                    return false;
                }

                if (!Objects.equals(actual, expected)) {
                    return false;
                }
            }
            return true;
        };
    }

    @Transactional(readOnly = true)
    public List<SoForJobfileDto> listForJobfile(RequestContext context, SoForJobfileSearch search) {
        String keyword = (search.getKeyword() == null || search.getKeyword().isBlank()) ? null : search.getKeyword();
        return soHeaderRepo.findAllForJobfile(
                context.getCompanyId(),
                keyword
        ).stream().map(soh -> SoForJobfileDto.builder()
                .id(soh.getId())
                .code(soh.getCode())
                .name(soh.getName())
                .customerCode(soh.getCustomerCode())
                .documentDate(soh.getDocumentDate())
                .totalAmountAfterTax(soh.getTotalAmountAfterTax())
                .currency(soh.getCurrency())
                .createDate(soh.getCreateDate())
                .build()).toList();
    }


}
