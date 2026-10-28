package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.ItemExchangeDTO;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DoGiRefUsageServiceTest {
    private final DoTransactionRepo sources = mock(DoTransactionRepo.class);
    private final RefUsageRepo usages = mock(RefUsageRepo.class);
    private final ItemClient items = mock(ItemClient.class);
    private final SoTransactionRepo soTransactions = mock(SoTransactionRepo.class);
    private final SoHeaderRepo soHeaders = mock(SoHeaderRepo.class);
    private final DoGiRefUsageService service = new DoGiRefUsageService(
            sources, usages, items, soTransactions, soHeaders);
    private final RequestContext context = RequestContext.of(137L, "tester");
    private DoTransaction source;

    @BeforeEach
    void setUp() {
        source = DoTransaction.builder().id(200L).companyId(137L).headerId(201L).headerCode("DO-001")
                .code("DO-001-1").itemId(10L).siteId(20L).warehouseId(30L).unit("BOX")
                .quantity(BigDecimal.TEN).status(1).build();
        when(sources.streamApprovedDoSources(137L, Set.of(200L))).thenAnswer(call -> Stream.of(source));
        when(sources.lockApprovedDoSources(137L, Set.of(200L))).thenReturn(List.of(source));
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet())).thenAnswer(call -> Stream.empty());
        ItemDTO item = ItemDTO.builder().id(10L).code("HH-001").name("Thép tấm").unit("PCS")
                .exchanges(List.of(ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS")
                        .rate(BigDecimal.TEN).status(1).build())).build();
        when(items.getMapByIds(context, Set.of(10L))).thenReturn(Map.of(10L, item));
    }

    @Test
    void validationUsesRefUsageAndDoesNotWrite() {
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet())).thenAnswer(call -> Stream.of(usage("GI-OTHER", "40")));
        RefUsageSoDTO checked = service.validateDoGiUsages(context, List.of(request("GI-001", "50"))).getFirst();
        assertEquals(0, checked.getRemainQuantity().compareTo(new BigDecimal("60")));
        assertEquals(0, checked.getQuantity().compareTo(new BigDecimal("5")));
        assertEquals("BOX", checked.getUnit());
        verify(usages, never()).saveAll(any());
    }

    @Test
    void remoteUsagePreventsOverdrawingDo() {
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet())).thenAnswer(call -> Stream.of(usage("GI-OTHER", "80")));
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(request("GI-001", "30"))));
    }

    @Test
    void sumsAllRowsIncludingOtherLocalDrafts() {
        RefUsageSoDTO first = request("GI-001", "60");
        RefUsageSoDTO second = request("GI-DRAFT", "50");
        second.setTargetTransId(2L);
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(first, second)));
    }

    @Test
    void repeatedRecordOfTheSameIssueIsANoOp() {
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet())).thenAnswer(call -> Stream.of(usage("GI-001", "50")));
        service.recordDoGiUsages(context, List.of(request("GI-001", "50")));
        verify(sources).lockApprovedDoSources(137L, Set.of(200L));
        verify(usages, never()).saveAll(any());
    }

    @Test
    void changedRetryCannotOverwritePostedUsage() {
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet())).thenAnswer(call -> Stream.of(usage("GI-001", "50")));
        assertThrows(BusinessException.class, () -> service.recordDoGiUsages(context, List.of(request("GI-001", "40"))));
        verify(usages, never()).saveAll(any());
    }

    @Test
    void releaseCanBeRepeatedAndDoesNotTouchAnotherIssue() {
        RefUsage own = usage("GI-001", "50");
        when(usages.streamDoGiUsagesByTargets(eq(137L), anySet(), anySet(), anySet(), anySet())).thenAnswer(call -> Stream.of(own));
        RefUsageSoDTO request = request("GI-001", "50");
        request.setBaseQuantity(new BigDecimal("50"));
        request.setBaseUnit("PCS");
        service.releaseDoGiUsages(context, List.of(request));
        service.releaseDoGiUsages(context, List.of(request));
        assertEquals(0, own.getBaseQuantity().signum());
        assertEquals(0, own.getQuantity().signum());
    }

    @Test
    void unapprovedOrMissingDoCannotBeRecorded() {
        when(sources.lockApprovedDoSources(137L, Set.of(200L))).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.recordDoGiUsages(context, List.of(request("GI-001", "10"))));
    }

    @Test
    void soMustMatchTheDoItemSiteAndWarehouse() {
        source.setRefId(300L);
        source.setRefHeaderCode("SO-001");
        SoTransaction so = SoTransaction.builder().id(300L).headerId(301L).itemId(99L).siteId(20L)
                .warehouseId(30L).build();
        when(soTransactions.findByCompanyIdAndIdIn(137L, Set.of(300L))).thenReturn(Stream.of(so));
        when(soHeaders.findByCompanyIdAndIdIn(137L, Set.of(301L))).thenReturn(Stream.of(
                SoHeader.builder().id(301L).code("SO-001").status(1).build()));
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(request("GI-001", "10"))));
    }

    @Test
    void sourceTenantAndTargetItemCodeAreValidated() {
        RefUsageSoDTO request = request("GI-001", "10");
        request.setTargetItemCode("HH-OTHER");
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(request)));
    }

    @Test
    void locationOnDoIsRejectedBeforeRecordingAnyUsage() {
        source.setLocationId(40L);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.recordDoGiUsages(context, List.of(request("GI-001", "10"))));
        assertEquals("9304", error.getCode());
        verify(usages, never()).saveAll(any());
    }

    @Test
    void locationOnLinkedSoIsRejectedEvenWhenDoHasNoLocation() {
        source.setRefId(300L);
        source.setRefHeaderCode("SO-001");
        SoTransaction so = SoTransaction.builder().id(300L).headerId(301L).itemId(10L).siteId(20L)
                .warehouseId(30L).locationId(40L).status(1).build();
        when(soTransactions.findByCompanyIdAndIdIn(137L, Set.of(300L))).thenAnswer(call -> Stream.of(so));
        when(soHeaders.findByCompanyIdAndIdIn(137L, Set.of(301L))).thenAnswer(call -> Stream.of(
                SoHeader.builder().id(301L).code("SO-001").status(1).build()));
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.validateDoGiUsages(context, List.of(request("GI-001", "10"))));
        assertEquals("9304", error.getCode());
        assertEquals("SO", error.getArgs()[5]);
        verify(usages, never()).saveAll(any());
    }

    @Test
    void nonTerminatingSourceUnitConversionIsRejectedInsteadOfRoundedSilently() {
        ItemDTO item = ItemDTO.builder().id(10L).code("HH-001").unit("PCS")
                .exchanges(List.of(ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS")
                        .rate(new BigDecimal("3")).status(1).build())).build();
        when(items.getMapByIds(context, Set.of(10L))).thenReturn(Map.of(10L, item));
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(request("GI-001", "1"))));
    }

    private RefUsageSoDTO request(String code, String quantity) {
        return RefUsageSoDTO.builder().sourceType("DO").sourceCode("DO-001").sourceTransId(200L)
                .targetType("INV-GI").targetCode(code).targetTransId(1L).targetItemCode("HH-001")
                .quantity(new BigDecimal(quantity)).unit("PCS").build();
    }

    private RefUsage usage(String code, String quantity) {
        return RefUsage.builder().id(800L).companyId(137L).sourceType("DO").sourceCode("DO-001")
                .sourceTransId(200L).targetType("INV-GI").targetCode(code).targetTransId(1L)
                .quantity(new BigDecimal(quantity).divide(BigDecimal.TEN)).unit("BOX")
                .baseQuantity(new BigDecimal(quantity)).baseUnit("PCS").status(1).build();
    }
}
