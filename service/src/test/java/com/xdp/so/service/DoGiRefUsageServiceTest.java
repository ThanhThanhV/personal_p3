package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.so.intergration.MdItemCatalog;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DoGiRefUsageServiceTest {
    private final DoTransactionRepo sources = mock(DoTransactionRepo.class);
    private final RefUsageRepo usages = mock(RefUsageRepo.class);
    private final MdItemCatalog items = mock(MdItemCatalog.class);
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
        when(items.activeItemsWithDetailsByIds(context, Set.of(10L))).thenReturn(Map.of(10L, item));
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
        when(items.activeItemsWithDetailsByIds(context, Set.of(10L))).thenReturn(Map.of(10L, item));
        assertThrows(BusinessException.class, () -> service.validateDoGiUsages(context, List.of(request("GI-001", "1"))));
    }

    @ParameterizedTest
    @CsvSource({"4,false", "10,false", "100,false", "4,true", "10,true", "100,true"})
    void partialSelectionsAcrossTenOrdersAndDeliveriesKeepEveryUsagePair(int selected, boolean record) {
        ManySourceFixture fixture = manySources(selected);
        Set<Long> ids = fixture.sources().stream().map(DoTransaction::getId).collect(Collectors.toSet());
        Map<Long, RefUsageSoDTO> expected = fixture.requests().stream()
                .collect(Collectors.toMap(RefUsageSoDTO::getTargetTransId, Function.identity()));

        if (record) {
            service.recordDoGiUsages(context, fixture.requests());

            // Đúng một batch chứa duy nhất các dòng được chọn; không phát sinh usage cho 96 dòng còn lại.
            verify(usages).saveAll(argThat(rows -> {
                List<RefUsage> saved = StreamSupport.stream(rows.spliterator(), false).toList();
                return saved.size() == selected && saved.stream().allMatch(row -> {
                    RefUsageSoDTO requested = expected.get(row.getTargetTransId());
                    return requested != null && requested.getSourceTransId().equals(row.getSourceTransId())
                            && requested.getSourceCode().equals(row.getSourceCode())
                            && row.getQuantity().multiply(BigDecimal.TEN).compareTo(requested.getQuantity()) == 0
                            && row.getBaseQuantity().compareTo(requested.getQuantity()) == 0;
                });
            }));
            verify(sources).lockApprovedDoSources(137L, ids);
            verify(sources, never()).streamApprovedDoSources(137L, ids);
        } else {
            List<RefUsageSoDTO> checked = service.validateDoGiUsages(context, fixture.requests());

            assertEquals(selected, checked.size());
            for (RefUsageSoDTO row : checked) {
                RefUsageSoDTO requested = expected.get(row.getTargetTransId());
                assertEquals(requested.getSourceTransId(), row.getSourceTransId());
                assertEquals(requested.getSourceCode(), row.getSourceCode());
                assertEquals("BOX", row.getUnit());
                assertEquals(0, row.getQuantity().multiply(BigDecimal.TEN).compareTo(requested.getQuantity()));
                assertTrue(row.getQuantity().compareTo(BigDecimal.ONE) < 0);
            }
            verify(usages, never()).saveAll(any());
            verify(sources, never()).lockApprovedDoSources(137L, ids);
        }
        verify(soTransactions).findByCompanyIdAndIdIn(eq(137L), anySet());
        verify(soHeaders).findByCompanyIdAndIdIn(eq(137L), anySet());
        verify(items).activeItemsWithDetailsByIds(context, Set.of(10L));
    }

    @Test
    void anotherGiCannotOverdrawOneSourceInsideAHundredBranchBatch() {
        ManySourceFixture fixture = manySources(100);
        RefUsageSoDTO original = fixture.requests().getLast();
        List<RefUsageSoDTO> requests = new ArrayList<>(fixture.requests());
        requests.add(RefUsageSoDTO.builder().sourceType("DO").sourceCode(original.getSourceCode())
                .sourceTransId(original.getSourceTransId()).targetType("INV-GI").targetCode("GI-OTHER")
                .targetTransId(999L).targetItemCode("HH-001").quantity(new BigDecimal("5")).unit("PCS").build());

        BusinessException failure = assertThrows(BusinessException.class,
                () -> service.recordDoGiUsages(context, requests));

        assertEquals("9302", failure.getCode());
        verify(usages, never()).saveAll(any());
    }

    @Test
    void retryingAHundredPartialUsagePairsDoesNotWriteThemAgain() {
        ManySourceFixture fixture = manySources(100);
        List<RefUsage> existing = service.validateDoGiUsages(context, fixture.requests()).stream()
                .map(row -> RefUsage.of(context, row)).toList();
        when(usages.streamDoGiUsagesBySources(eq(137L), anySet(), anySet()))
                .thenAnswer(call -> existing.stream());

        service.recordDoGiUsages(context, fixture.requests());

        verify(usages, never()).saveAll(any());
    }

    private record ManySourceFixture(List<DoTransaction> sources, List<RefUsageSoDTO> requests) {
    }

    /** Chọn một phần dòng từ lưới 10 DO × 10 SO; mỗi dòng DO là 1 BOX, GI chỉ lấy 1–6 PCS/10 PCS. */
    private ManySourceFixture manySources(int selected) {
        List<DoTransaction> rows = new ArrayList<>();
        List<RefUsageSoDTO> requests = new ArrayList<>();
        Map<Long, SoTransaction> orders = new LinkedHashMap<>();
        Map<Long, SoHeader> headers = new LinkedHashMap<>();
        for (int index = 0; index < selected; index++) {
            int position = selected == 4 ? List.of(0, 1, 35, 90).get(index)
                    : selected == 10 ? index * 11 : index;
            int delivery = position / 10 + 1;
            int order = position % 10 + 1;
            long sourceId = 10000L + position;
            long soId = 30000L + order;
            long soHeaderId = 50000L + order;
            String doCode = "DO-" + delivery;
            String soCode = "SO-" + order;
            BigDecimal quantity = BigDecimal.valueOf(selected == 4 ? List.of(2, 3, 4, 1).get(index)
                    : selected == 100 ? 6 : order % 4 + 1);
            rows.add(DoTransaction.builder().id(sourceId).companyId(137L).headerId(20000L + delivery)
                    .headerCode(doCode).code(doCode + "-" + order).itemId(10L).siteId(20L).warehouseId(30L)
                    .unit("BOX").quantity(BigDecimal.ONE).status(1).refId(soId)
                    .refHeaderCode(soCode).refCode(soCode + "-1").build());
            orders.putIfAbsent(soId, SoTransaction.builder().id(soId).companyId(137L).headerId(soHeaderId)
                    .headerCode(soCode).itemId(10L).siteId(20L).warehouseId(30L).status(1).build());
            headers.putIfAbsent(soHeaderId, SoHeader.builder().id(soHeaderId).companyId(137L)
                    .code(soCode).status(1).build());
            requests.add(RefUsageSoDTO.builder().sourceType("DO").sourceCode(doCode).sourceTransId(sourceId)
                    .targetType("INV-GI").targetCode("GI-001").targetTransId(index + 1L)
                    .targetItemCode("HH-001").quantity(quantity).unit("PCS").build());
        }
        Set<Long> ids = rows.stream().map(DoTransaction::getId).collect(Collectors.toSet());
        when(sources.streamApprovedDoSources(137L, ids)).thenAnswer(call -> rows.stream());
        when(sources.lockApprovedDoSources(137L, ids)).thenReturn(rows);
        when(soTransactions.findByCompanyIdAndIdIn(137L, orders.keySet()))
                .thenAnswer(call -> orders.values().stream());
        when(soHeaders.findByCompanyIdAndIdIn(137L, headers.keySet()))
                .thenAnswer(call -> headers.values().stream());
        return new ManySourceFixture(rows, requests);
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
