package com.xdp.so.controller;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.utils.IdCollector;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.factory.SoTypeExtensionFactory;
import com.xdp.so.handler.transaction.BaseTransactionHandler;
import com.xdp.so.handler.transaction.BusinessHandler;
import com.xdp.so.handler.transaction.so.SoTransactionBusiness;
import com.xdp.so.handler.transaction.so.SoTransactionHandler;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.provider.ISoTypeExtension;
import com.xdp.so.service.support.EntityReferenceResolver;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.request.SoRequest;
import com.xdp.so.dto.response.CreditCheckResult;
import com.xdp.so.dto.response.SoResponse;
import com.xdp.so.factory.SoHeaderExtensionFactory;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.provider.ISoHeaderExtension;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.CreditLimitCheckService;
import com.xdp.so.service.SoHeaderService;
import com.xdp.so.service.SyncProdRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SoHeaderControllerValidateTest {
    @Mock SoHeaderRepo soHeaderRepo;
    @Mock SoTransactionRepo soTransactionRepo;
    @Mock CreditLimitCheckService creditLimitCheckService;
    @Mock SoHeaderExtensionFactory soHeaderExtensionFactory;
    @Mock ISoHeaderExtension extension;
    @Mock TransactionProcessor processor;
    @InjectMocks @org.mockito.Spy SoHeaderService service;

    private SoHeaderController controller;
    private final RequestContext context = RequestContext.of(1L, "user1");

    @BeforeEach
    void setUp() throws Exception {
        controller = new SoHeaderController(service, mock(SyncProdRequestService.class));
        Field field = SoHeaderController.class.getDeclaredField("expectedInternalKey");
        field.setAccessible(true);
        field.set(controller, "internal-secret");
        lenient().when(soHeaderExtensionFactory.get(1L)).thenReturn(extension);
    }

    private SoRequest request() {
        SoHeaderDTO header = new SoHeaderDTO();
        header.setCurrency("VND");
        header.setExchangeRate(BigDecimal.ONE);
        SoRequest request = new SoRequest();
        request.setHeader(header);
        return request;
    }

    private SoResponse validate(String key, SoRequest request) {
        try (MockedStatic<StaticContextAccessor> beans = mockStatic(StaticContextAccessor.class)) {
            beans.when(() -> StaticContextAccessor.getBean(TransactionProcessor.class)).thenReturn(processor);
            ResponseEntity<?> response = controller.validate(1L, "user1", key, request);
            assertEquals(200, response.getStatusCode().value());
            // handlerSuccess bọc SoResponse trong BaseResponse.
            return (SoResponse) ((com.xdp.lib.dto.BaseResponse<?>) response.getBody()).getData();
        }
    }

    @Test
    void validHeaderAndItemReturnSuccessWithoutGeneratingCodeOrWriting() {
        SoRequest request = request();
        SoTransactionDTO line = new SoTransactionDTO();
        line.setItemCode("ITEM-1");
        line.setUnit("PCS");
        line.setQuantity(BigDecimal.ONE);
        TransactionRequest<SoTransactionDTO> item = new TransactionRequest<>();
        item.setTransactions(List.of(line));
        request.setItem(item);

        SoResponse result = validate(null, request);

        assertNotNull(result.getHeader());
        assertFalse(result.getItem().isError());
        com.xdp.scm_so.sdk.dto.SoResponse sdkResponse = com.xdp.scm_so.sdk.dto.SoResponse.builder()
                .header(new com.xdp.scm_so.sdk.dto.SoHeaderDTO())
                .item(com.xdp.scm_so.sdk.dto.SoResponse.Info.builder().error(result.getItem().isError()).build())
                .build();
        assertTrue(sdkResponse.isSuccess());
        verify(processor).processValidate(any(), eq("SO"), same(request.getHeader()), same(item));
        verify(processor, never()).process(any(), anyString(), any(), any());
        verify(service, never()).generateCode(any(), any());
        verifyNoInteractions(soHeaderRepo, soTransactionRepo);
        assertNull(request.getHeader().getCode());
    }

    @Test
    void missingRequestOrHeaderThrowsRequestRequired() {
        BusinessException missingRequest = assertThrows(BusinessException.class, () -> service.validatePreflight(context, null));
        BusinessException missingHeader = assertThrows(BusinessException.class, () -> service.validatePreflight(context, new SoRequest()));
        assertEquals("1501", missingRequest.getCode());
        assertEquals("1501", missingHeader.getCode());
    }

    @Test
    void trustedCrmNeedsCrmClaimAndAuthorizedKey() {
        for (String key : List.of("scm-so", "internal-secret")) {
            SoRequest request = request();
            request.setSourceSystem("CRM");
            validate(key, request);
            assertTrue(request.getHeader().isTrustedCrmSource());
            assertEquals("CRM", request.getHeader().getSourceSystem());
        }
        SoRequest untrusted = request();
        untrusted.setSourceSystem("CRM");
        validate(null, untrusted);
        assertFalse(untrusted.getHeader().isTrustedCrmSource());
    }

    @Test
    void creditBlockReturns422() {
        SoRequest request = request();
        request.getHeader().setCustomerId(9L);
        when(creditLimitCheckService.check(any(), eq(9L), any(), any(), any()))
                .thenReturn(CreditCheckResult.block(BigDecimal.TEN, BigDecimal.ZERO, "VND", "blocked"));

        ResponseEntity<?> response = controller.validate(1L, "user1", null, request);

        assertEquals(422, response.getStatusCode().value());
        assertEquals("BLOCK", ((SoResponse) response.getBody()).getCreditCheckStatus());
        verifyNoInteractions(soHeaderRepo, soTransactionRepo, processor);
    }

    @Test
    void unconfirmedCreditWarningReturns200WithoutValidatingItems() {
        SoRequest request = request();
        request.getHeader().setCustomerId(9L);
        when(creditLimitCheckService.check(any(), eq(9L), any(), any(), any()))
                .thenReturn(CreditCheckResult.warning(BigDecimal.TEN, BigDecimal.ONE, "VND"));

        SoResponse result = validate(null, request);

        assertEquals("WARNING", result.getCreditCheckStatus());
        assertNull(result.getHeader());
        verifyNoInteractions(processor, soHeaderRepo, soTransactionRepo);
    }

    @Test
    void preflightBusinessReportsMissingItemAndNonPositiveQuantityWithoutPersisting() {
        EntityReferenceResolver resolver = mock(EntityReferenceResolver.class);
        SoTransactionExtensionFactory transactionExtensions = mock(SoTransactionExtensionFactory.class);
        SoTypeExtensionFactory typeExtensions = mock(SoTypeExtensionFactory.class);
        SoTransactionBusiness business = new SoTransactionBusiness(mock(SoTransactionHandler.class),
                transactionExtensions, typeExtensions, new ObjectMapper());
        when(transactionExtensions.get(1L)).thenReturn(mock(ISoTransactionExtension.class));
        when(typeExtensions.get(1L)).thenReturn(mock(ISoTypeExtension.class));
        RefTransactionResponse<SoTransactionDTO> refs = new RefTransactionResponse<>();
        ItemDTO knownItem = new ItemDTO();
        knownItem.setId(1L);
        knownItem.setCode("ITEM-1");
        refs.setItemDTOMap(new HashMap<>(Map.of("ITEM-1", knownItem)));
        refs.setTransactionDTOMap(new HashMap<>());
        class ReadOnlyHandler extends BaseTransactionHandler<SoHeaderDTO, SoTransactionDTO> {
            boolean wrote;
            @Override public List<String> getTypes() { return List.of("SO"); }
            @Override public BusinessHandler<SoHeaderDTO, SoTransactionDTO> getBusinessHandler() { return business; }
            @Override public RefTransactionResponse<SoTransactionDTO> loadReferences(
                    RequestContext context, IdCollector ids, Set<Long> deleted) { return refs; }
            @Override public void persistAll(RequestContext context, SoHeaderDTO header,
                    RefTransactionResponse<SoTransactionDTO> response, Set<Long> deleted) { wrote = true; }
            @Override public void updateHeader(RequestContext context, SoHeaderDTO header) { wrote = true; }
        }
        ReadOnlyHandler handler = new ReadOnlyHandler();
        try {
            Field resolverField = BaseTransactionHandler.class.getDeclaredField("entityReferenceResolver");
            resolverField.setAccessible(true);
            resolverField.set(handler, resolver);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        TransactionProcessor realProcessor = new TransactionProcessor(List.of(handler));
        SoRequest request = request();
        request.getHeader().setType("ZOR1");
        SoTransactionDTO missing = new SoTransactionDTO();
        missing.setId(11L);
        missing.setUnit("PCS");
        missing.setQuantity(BigDecimal.ONE);
        missing.setSellingPrice(BigDecimal.ONE);
        SoTransactionDTO zero = new SoTransactionDTO();
        zero.setId(12L);
        zero.setItemCode("ITEM-1");
        zero.setUnit("PCS");
        zero.setQuantity(BigDecimal.ZERO);
        zero.setSellingPrice(BigDecimal.ONE);
        TransactionRequest<SoTransactionDTO> items = new TransactionRequest<>();
        items.setTransactions(List.of(missing, zero));
        request.setItem(items);

        try (MockedStatic<StaticContextAccessor> beans = mockStatic(StaticContextAccessor.class)) {
            beans.when(() -> StaticContextAccessor.getBean(TransactionProcessor.class)).thenReturn(realProcessor);
            SoResponse result = service.validatePreflight(context, request);
            assertNull(result.getHeader());
            assertTrue(result.getItem().isError());
            assertTrue(result.getItem().getInfoMessages().get(11L).stream().anyMatch(m -> "item".equals(m.getField())));
            assertTrue(result.getItem().getInfoMessages().get(12L).stream().anyMatch(m -> "quantity".equals(m.getField())));

            missing.setItemCode("ITEM-1");
            zero.setQuantity(BigDecimal.ONE);
            SoResponse valid = service.validatePreflight(context, request);
            assertNotNull(valid.getHeader());
            assertFalse(valid.getItem().isError());
        }
        assertFalse(handler.wrote);
        verifyNoInteractions(soHeaderRepo, soTransactionRepo);
    }

    @Test
    void invalidLinesReturnErrorsByLineWithoutHeaderOrWrites() {
        SoRequest request = request();
        TransactionRequest<SoTransactionDTO> item = new TransactionRequest<>();
        SoTransactionDTO missingItem = new SoTransactionDTO();
        missingItem.setId(11L);
        SoTransactionDTO invalidQuantity = new SoTransactionDTO();
        invalidQuantity.setId(12L);
        invalidQuantity.setItemCode("ITEM-1");
        invalidQuantity.setQuantity(BigDecimal.ZERO);
        item.setTransactions(List.of(missingItem, invalidQuantity));
        request.setItem(item);
        InfoMessageDTO itemError = InfoMessageDTO.builder().field("item").message("required").build();
        InfoMessageDTO quantityError = InfoMessageDTO.builder().field("quantity").message("invalid").build();
        when(processor.processValidate(any(), anyString(), any(), same(item)))
                .thenReturn(Map.of(11L, List.of(itemError), 12L, List.of(quantityError)));

        SoResponse result = validate(null, request);

        assertNull(result.getHeader());
        assertTrue(result.getItem().isError());
        assertFalse(new com.xdp.scm_so.sdk.dto.SoResponse().isSuccess());
        assertEquals("item", result.getItem().getInfoMessages().get(11L).getFirst().getField());
        assertEquals("quantity", result.getItem().getInfoMessages().get(12L).getFirst().getField());
        verifyNoInteractions(soHeaderRepo, soTransactionRepo);
    }
}
