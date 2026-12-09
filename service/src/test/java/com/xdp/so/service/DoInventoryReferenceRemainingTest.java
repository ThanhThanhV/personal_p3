package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.scm_inv.sdk.client.SiteClient;
import com.xdp.scm_inv.sdk.client.WarehouseClient;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.request.IDTypeRequest;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.service.support.EntityReferenceResolver;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DoInventoryReferenceRemainingTest {
    @Mock private DoTransactionRepo doTransactionRepo;
    @Mock private RefUsageRepo refUsageRepo;
    @Mock private EntityReferenceResolver entityReferenceResolver;
    @Mock private MdItemCatalog mdItemCatalog;
    @Mock private SiteClient siteClient;
    @Mock private WarehouseClient warehouseClient;
    @Mock private SharedItemWarehouseAPI sharedItemWarehouseAPI;
    @InjectMocks private DoTransactionService service;

    @Test
    void fullUsageDisappearsFromHeaderAndMixedTransactionReferences() {
        RequestContext context = RequestContext.of(137L, "tester");
        when(doTransactionRepo.getListDataByHeaderIds(eq(137L), any(), eq(Set.of(201L))))
                .thenAnswer(call -> Stream.of(line(200L), line(202L)));
        when(doTransactionRepo.getListDataByTransactionIds(eq(137L), any(), eq(Set.of(203L))))
                .thenAnswer(call -> Stream.of(line(203L)));
        when(mdItemCatalog.activeItemsWithDetailsByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(
                10L, ItemDTO.builder().id(10L).code("HH-001").unit("PCS").build()));
        when(siteClient.getMapByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(
                20L, SiteDTO.builder().id(20L).code("SITE-A").build()));
        when(warehouseClient.getMapByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(
                30L, WarehouseDTO.builder().id(30L).code("WH-A").build()));
        when(sharedItemWarehouseAPI.getInfoExchanges(any(RequestContext.class), anyList())).thenReturn(List.of());
        when(refUsageRepo.sumDoGiUsage(137L, Set.of(200L, 202L, 203L), Set.of("DO-001"))).thenAnswer(call ->
                Stream.of(new InventoryUsageSummary(200L, new BigDecimal("100")),
                        new InventoryUsageSummary(202L, new BigDecimal("40")),
                        new InventoryUsageSummary(203L, new BigDecimal("100"))));
        SiteRequest request = SiteRequest.builder().requests(List.of(
                IDTypeRequest.builder().type("HEADER").id(201L).build(),
                IDTypeRequest.builder().type("TRANSACTION").id(200L).build(),
                IDTypeRequest.builder().type("TRANSACTION").id(203L).build())).build();

        List<DoTransactionDTO> remaining = service.getListByForInv(context, request);

        assertEquals(1, remaining.size());
        assertEquals(202L, remaining.getFirst().getId());
        assertEquals(0, remaining.getFirst().getRemainingInfo().getRemainingQuantity().compareTo(new BigDecimal("60")));
        assertEquals("DO-001", remaining.getFirst().getRefHeaderCode());
        verify(mdItemCatalog).activeItemsWithDetailsByIds(any(RequestContext.class), anySet());
        verify(siteClient).getMapByIds(any(RequestContext.class), anySet());
        verify(warehouseClient).getMapByIds(any(RequestContext.class), anySet());
        verify(sharedItemWarehouseAPI).getInfoExchanges(any(RequestContext.class), anyList());
    }

    private DoTransactionDTO line(Long id) {
        return DoTransactionDTO.builder().id(id).code("DO-LINE-" + id).headerId(201L).headerCode("DO-001")
                .itemId(10L).siteId(20L).warehouseId(30L).unit("PCS").quantity(new BigDecimal("100")).build();
    }
}
