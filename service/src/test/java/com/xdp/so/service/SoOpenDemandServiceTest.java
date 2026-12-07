package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.api.SharedItemAPI;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.dto.projection.SoDoUsageLine;
import com.xdp.so.dto.projection.SoOpenLine;
import com.xdp.so.dto.response.SoOpenDemandDTO;
import com.xdp.so.dto.search.SoOpenDemandSearch;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoTransactionRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Nhu cầu SO còn phải giao: trừ SL đã xuất kho qua DO (không trừ SL mới lập DO), lọc ngày giao, mã hàng. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SoOpenDemandServiceTest {

    private static final Long CID = 137L;
    private static final RequestContext CTX = RequestContext.of(CID, "tester");
    private static final Instant D10 = Instant.parse("2026-12-10T00:00:00Z");
    private static final Instant D20 = Instant.parse("2026-12-20T00:00:00Z");

    @Mock SoTransactionRepo soTransactionRepo;
    @Mock RefUsageRepo refUsageRepo;
    @Mock SharedItemAPI itemApi;
    @InjectMocks SoOpenDemandService service;

    private static SoOpenLine line(long id, String qty, Instant firstDelivery, Instant shipping) {
        return new SoOpenLine(id, 100L, "SO-1", 7L, "Hộp", 1L, 2L, "Cái", new BigDecimal(qty),
                firstDelivery, null, shipping, Instant.parse("2026-11-01T00:00:00Z"));
    }

    private static ItemDTO item() {
        ItemDTO item = new ItemDTO();
        item.setId(7L);
        item.setCode("TP01");
        item.setName("Hộp");
        return item;
    }

    @Test
    void openQty_subtractsIssuedPartOfDeliveryOrders() {
        when(soTransactionRepo.findOpenDemandLines(eq(CID), eq(1), eq(true), any(), eq(true), any()))
                .thenReturn(List.of(line(11L, "100", D10, null)));
        // 2 DO từ dòng SO: DO-A 40 (đã xuất 30/40), DO-B 20 (chưa xuất)
        when(refUsageRepo.findSoDoUsages(eq(CID), any())).thenReturn(List.of(
                new SoDoUsageLine(11L, 21L, "DO-A", new BigDecimal("40"), new BigDecimal("40")),
                new SoDoUsageLine(11L, 22L, "DO-B", new BigDecimal("20"), new BigDecimal("20"))));
        when(refUsageRepo.sumDoGiUsage(eq(CID), any(), any()))
                .thenReturn(Stream.of(new InventoryUsageSummary(21L, new BigDecimal("30"))));
        when(itemApi.getMapByIds(any(), any())).thenReturn(Map.of(7L, item()));

        List<SoOpenDemandDTO> result = service.findOpenDemand(CTX, new SoOpenDemandSearch());

        assertEquals(1, result.size());
        SoOpenDemandDTO dto = result.get(0);
        assertEquals("TP01", dto.getItemCode());
        assertEquals(0, new BigDecimal("60").compareTo(dto.getDeliveryOrderedQty()));
        assertEquals(0, new BigDecimal("30").compareTo(dto.getDeliveredQty()));
        assertEquals(0, new BigDecimal("70").compareTo(dto.getOpenQty()));
        assertEquals(D10, dto.getDeliveryDate());
    }

    @Test
    void fullyIssuedLine_excluded_andIssuedCappedAtDeliveryOrderQty() {
        when(soTransactionRepo.findOpenDemandLines(eq(CID), eq(1), anyBoolean(), any(), anyBoolean(), any()))
                .thenReturn(List.of(line(11L, "50", D10, null)));
        when(refUsageRepo.findSoDoUsages(eq(CID), any())).thenReturn(List.of(
                new SoDoUsageLine(11L, 21L, "DO-A", new BigDecimal("50"), new BigDecimal("50"))));
        when(refUsageRepo.sumDoGiUsage(eq(CID), any(), any()))
                .thenReturn(Stream.of(new InventoryUsageSummary(21L, new BigDecimal("80")))); // xuất vượt DO

        assertTrue(service.findOpenDemand(CTX, new SoOpenDemandSearch()).isEmpty());
    }

    @Test
    void deliveryDateFilter_keepsOverdueAndFallsBackToShippingDate() {
        when(soTransactionRepo.findOpenDemandLines(eq(CID), eq(1), anyBoolean(), any(), anyBoolean(), any()))
                .thenReturn(List.of(line(11L, "10", D10, null), line(12L, "10", null, D20)));
        when(refUsageRepo.findSoDoUsages(eq(CID), any())).thenReturn(List.of());
        when(itemApi.getMapByIds(any(), any())).thenReturn(Map.of(7L, item()));

        List<SoOpenDemandDTO> result = service.findOpenDemand(CTX,
                SoOpenDemandSearch.builder().toDeliveryDate(Instant.parse("2026-12-15T00:00:00Z")).build());

        assertEquals(1, result.size());
        assertEquals(11L, result.get(0).getSoTransactionId());
    }

    @Test
    void unknownItemCodes_returnEmptyWithoutQueryingLines() {
        when(itemApi.getMapByCodes(any(), eq(Set.of("KHONG_CO")))).thenReturn(Map.of());

        assertTrue(service.findOpenDemand(CTX, SoOpenDemandSearch.builder().itemCodes(Set.of("KHONG_CO")).build()).isEmpty());
        verify(soTransactionRepo, never()).findOpenDemandLines(any(), any(), anyBoolean(), any(), anyBoolean(), any());
    }

    @Test
    void itemCodes_resolvedToIdsForFilter() {
        when(itemApi.getMapByCodes(any(), eq(Set.of("TP01")))).thenReturn(Map.of("TP01", item()));
        when(soTransactionRepo.findOpenDemandLines(eq(CID), eq(1), eq(false), eq(Set.of(7L)), eq(true), any()))
                .thenReturn(List.of(line(11L, "10", D10, null)));
        when(refUsageRepo.findSoDoUsages(eq(CID), any())).thenReturn(List.of());
        when(itemApi.getMapByIds(any(), any())).thenReturn(Map.of(7L, item()));

        assertEquals(1, service.findOpenDemand(CTX, SoOpenDemandSearch.builder().itemCodes(Set.of("TP01")).build()).size());
    }
}
