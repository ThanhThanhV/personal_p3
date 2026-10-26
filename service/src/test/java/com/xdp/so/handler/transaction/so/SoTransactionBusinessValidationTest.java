package com.xdp.so.handler.transaction.so;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.factory.SoTypeExtensionFactory;
import com.xdp.so.provider.ISoTypeExtension;
import com.xdp.so.utils.ApplicationConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SoTransactionBusinessValidationTest {

    private SoTransactionHandler handler;
    private SoTransactionExtensionFactory soTransactionExtensionFactory;
    private SoTypeExtensionFactory soTypeExtFactory;
    private ObjectMapper objectMapper;
    private SoTransactionBusiness business;

    private RequestContext context;
    private RefTransactionResponse<SoTransactionDTO> refResponse;
    private Map<Long, List<InfoMessageDTO>> infoMessages;

    @BeforeEach
    void setUp() {
        handler = mock(SoTransactionHandler.class);
        soTransactionExtensionFactory = mock(SoTransactionExtensionFactory.class);
        soTypeExtFactory = mock(SoTypeExtensionFactory.class);
        ISoTypeExtension typeExt = mock(ISoTypeExtension.class);
        when(soTypeExtFactory.get(any())).thenReturn(typeExt);
        objectMapper = new ObjectMapper();
        business = new SoTransactionBusiness(handler, soTransactionExtensionFactory, soTypeExtFactory, objectMapper);

        context = RequestContext.builder().companyId(1L).requester("test").build();
        refResponse = new RefTransactionResponse<>();
        Map<String, ItemDTO> itemMap = new HashMap<>();
        ItemDTO existingItem = new ItemDTO();
        existingItem.setId(99L);
        existingItem.setCode("ITEM-01");
        existingItem.setName("Item 01");
        itemMap.put("ITEM-01", existingItem);
        refResponse.setItemDTOMap(itemMap);
        refResponse.setTransactionDTOMap(new HashMap<>());
        infoMessages = new HashMap<>();
    }

    private SoTransactionDTO createValidRecord() {
        SoTransactionDTO r = new SoTransactionDTO();
        r.setId(10L);
        r.setItemCode("ITEM-01");
        r.setUnit("PCS");
        r.setQuantity(new BigDecimal("10"));
        r.setSellingPrice(new BigDecimal("100"));
        r.setExtData(new HashMap<>());
        return r;
    }

    // ─── validateCommon tests ────────────────────────────────────────

    @Test
    void standardSoRejectsZeroOrNegativeQuantity() {
        SoHeaderDTO standardHeader = new SoHeaderDTO();
        standardHeader.setTrustedCrmSource(false);

        SoTransactionDTO zeroQty = createValidRecord();
        zeroQty.setQuantity(BigDecimal.ZERO);
        business.validateCommon(standardHeader, zeroQty, true, refResponse, infoMessages);
        assertTrue(infoMessages.containsKey(10L));
        assertEquals("quantity", infoMessages.get(10L).getFirst().getField());

        infoMessages.clear();
        SoTransactionDTO negQty = createValidRecord();
        negQty.setQuantity(new BigDecimal("-5"));
        business.validateCommon(standardHeader, negQty, true, refResponse, infoMessages);
        assertTrue(infoMessages.containsKey(10L));
        assertEquals("quantity", infoMessages.get(10L).getFirst().getField());
    }

    @Test
    void trustedCrmSoAllowsZeroOrNegativeQuantity() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setTrustedCrmSource(true);

        SoTransactionDTO zeroQty = createValidRecord();
        zeroQty.setQuantity(BigDecimal.ZERO);
        business.validateCommon(crmHeader, zeroQty, true, refResponse, infoMessages);
        assertFalse(infoMessages.containsKey(10L));

        SoTransactionDTO negQty = createValidRecord();
        negQty.setQuantity(new BigDecimal("-3.5"));
        business.validateCommon(crmHeader, negQty, true, refResponse, infoMessages);
        assertFalse(infoMessages.containsKey(10L));
    }

    @Test
    void trustedCrmSoStillRejectsNullQuantity() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setTrustedCrmSource(true);

        SoTransactionDTO nullQty = createValidRecord();
        nullQty.setQuantity(null);
        business.validateCommon(crmHeader, nullQty, true, refResponse, infoMessages);
        assertTrue(infoMessages.containsKey(10L));
        assertEquals("quantity", infoMessages.get(10L).getFirst().getField());
    }

    @Test
    void trustedCrmSoStillRejectsMissingUnitAndMissingItemCode() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setTrustedCrmSource(true);

        SoTransactionDTO noUnit = createValidRecord();
        noUnit.setUnit(null);
        business.validateCommon(crmHeader, noUnit, true, refResponse, infoMessages);
        assertTrue(infoMessages.containsKey(10L));
        assertEquals("unit", infoMessages.get(10L).getFirst().getField());

        infoMessages.clear();
        SoTransactionDTO noItem = createValidRecord();
        noItem.setItemCode(null);
        business.validateCommon(crmHeader, noItem, true, refResponse, infoMessages);
        assertTrue(infoMessages.containsKey(10L));
        assertEquals("item", infoMessages.get(10L).getFirst().getField());
    }

    // ─── processRecord tests ─────────────────────────────────────────

    @Test
    void standardSoRejectsNullSellingPrice() {
        SoHeaderDTO standardHeader = new SoHeaderDTO();
        standardHeader.setType("ZOR1");
        standardHeader.setTrustedCrmSource(false);

        SoTransactionDTO record = createValidRecord();
        record.setSellingPrice(null);
        business.processRecord(context, standardHeader, record, refResponse, true, infoMessages);

        assertTrue(infoMessages.containsKey(10L));
        assertEquals("sellingPrice", infoMessages.get(10L).getFirst().getField());
    }

    @Test
    void trustedCrmSoAllowsNullSellingPrice() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setType("ZOR1");
        crmHeader.setTrustedCrmSource(true);

        SoTransactionDTO record = createValidRecord();
        record.setSellingPrice(null);
        business.processRecord(context, crmHeader, record, refResponse, true, infoMessages);

        assertFalse(infoMessages.containsKey(10L));
    }

    @Test
    void trustedCrmSoStillRejectsNonExistentItem() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setType("ZOR1");
        crmHeader.setTrustedCrmSource(true);

        SoTransactionDTO record = createValidRecord();
        record.setItemCode("NON_EXISTING");
        business.processRecord(context, crmHeader, record, refResponse, true, infoMessages);

        assertTrue(infoMessages.containsKey(10L));
        assertEquals("item", infoMessages.get(10L).getFirst().getField());
    }
}
