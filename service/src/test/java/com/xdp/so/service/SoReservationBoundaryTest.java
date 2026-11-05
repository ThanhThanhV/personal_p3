package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.api.SharedItemAPI;
import com.xdp.scm_inv.sdk.api.SharedSiteAPI;
import com.xdp.scm_inv.sdk.api.SharedWarehouseAPI;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.intergration.SoInventoryReservationClient;
import com.xdp.so.model.SoHeader;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.support.EntityReferenceResolver;
import com.xdp.so.service.support.SoReservationValidator;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import com.xdp.workflow.sdk.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SoReservationBoundaryTest {
    @Test
    void inactiveSiteIsRejectedBeforeWorkflowOrReservationWithBusinessDetails() {
        stubMasterData();
        site.setStatus(0);
        BusinessException failure = assertThrows(BusinessException.class,
                () -> service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(line(200L)), false));
        assertEquals("3212", failure.getCode());
        assertTrue(List.of(failure.getArgs()).containsAll(
                List.of("SO-001", "TPS-000377", "06QTGINZA", "MLBEP0101")));
        verifyNoInteractions(inventoryReservations, workflowService);
    }

    @Mock private SharedItemAPI items;
    @Mock private SharedSiteAPI sites;
    @Mock private SharedWarehouseAPI warehouses;
    @Mock private SoInventoryReservationClient inventoryReservations;
    @Mock private SoHeaderRepo soHeaderRepo;
    @Mock private SoTransactionRepo soTransactionRepo;
    @Mock private WorkflowService workflowService;
    @InjectMocks private SoHeaderService service;
    private SiteDTO site;
    private WarehouseDTO warehouse;
    private final RequestContext context = RequestContext.of(137L, "tester");

    @BeforeEach
    void useTheProductionBatchResolver() throws Exception {
        Field resolver = SoHeaderService.class.getDeclaredField("reservationValidator");
        resolver.setAccessible(true);
        resolver.set(service, new SoReservationValidator(new EntityReferenceResolver(items, sites, warehouses)));
    }

    @Test
    void workflowRowsWithOnlyIdsAreEnrichedOnceBeforeSendingCodesToInventory() {
        stubMasterData();
        SoHeader header = header("AUTO");

        service.processSoTransactionWithWarehouse(context, header, List.of(line(200L), line(201L)), false);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BaseTransactionDTO>> payload = ArgumentCaptor.forClass(List.class);
        verify(inventoryReservations).reserve(eq(context), eq("SO-001"), payload.capture());
        assertEquals(2, payload.getValue().size());
        for (BaseTransactionDTO row : payload.getValue()) {
            assertEquals("TPS-000377", row.getItemCode());
            assertEquals("06QTGINZA", row.getSiteCode());
            assertEquals("MLBEP0101", row.getWarehouseCode());
            assertEquals(100L, row.getHeaderId());
            assertEquals("SO-001", row.getHeaderCode());
            assertEquals(BigDecimal.TEN, row.getQuantity());
        }
        verify(items).getMapByIds(context, Set.of(10L));
        verify(sites).getMapByIds(context, Set.of(20L));
        verify(warehouses).getMapByIds(context, Set.of(30L));
    }

    @Test
    void cancellingAlsoResolvesCodesBeforeReleasingTheSameSo() {
        stubMasterData();

        service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(line(200L)), true);

        verify(inventoryReservations).release(eq(context), eq("SO-001"), anyList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"NONE", "MANUAL"})
    void unreservedPoliciesNeverQueryInventoryOrSendReservationCommands(String policy) {
        service.processSoTransactionWithWarehouse(context, header(policy), List.of(line(200L)), false);
        service.processSoTransactionWithWarehouse(context, header(policy), List.of(line(200L)), true);

        verifyNoInteractions(items, sites, warehouses, inventoryReservations);
    }

    @Test
    void missingMasterCodeFailsBeforeAnyReservationCommand() {
        when(items.getMapByIds(context, Set.of(10L))).thenReturn(Map.of());
        when(sites.getMapByIds(context, Set.of(20L))).thenReturn(Map.of());
        when(warehouses.getMapByIds(context, Set.of(30L))).thenReturn(Map.of());

        BusinessException failure = assertThrows(BusinessException.class, () ->
                service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(line(200L)), false));

        assertEquals("3202", failure.getCode());
        assertEquals("SO-001", failure.getArgs()[0]);
        verifyNoInteractions(inventoryReservations);
    }

    @Test
    void rejectedWarehouseReservationCancelsWorkflowAndDoesNotSavePendingStatus() {
        stubMasterData();
        SoHeader header = header("AUTO");
        when(soHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(soTransactionRepo.getSoTransactionDTOsBy(137L, 100L)).thenReturn(Stream.of(line(200L)));
        BusinessException rejection = new BusinessException(ValidationCode.so_inventory_rejected,
                "SO-001", "TPS-000377: insufficient stock");
        doThrow(rejection).when(inventoryReservations).reserve(eq(context), eq("SO-001"), anyList());

        BusinessException failure = assertThrows(BusinessException.class, () -> service.startRequest(context, 100L));

        assertSame(rejection, failure);
        assertEquals(5, header.getStatus());
        verify(workflowService).cancelRequest(eq(context), eq(100L), anyString(), eq("SO"));
        verify(soHeaderRepo, never()).save(any());
        verify(inventoryReservations, never()).release(any(), anyString(), anyList());
    }

    @ParameterizedTest
    @CsvSource({"AUTO,true,", "AUTO,true,rack", "AUTO,false,rack", "NONE,true,", "NONE,true,rack",
            "NONE,false,rack", "MANUAL,true,", "MANUAL,true,rack", "MANUAL,false,rack"})
    void locationConfigurationDoesNotReplaceTheInventoryStockDecision(String policy, boolean siteLocations,
                                                                      String warehouseLevel) {
        if (policy.equals("AUTO")) {
            stubMasterData();
            site.setIsLocation(siteLocations);
            warehouse.setMaxLocationType(warehouseLevel);
        }
        SoHeader header = header(policy);
        when(soHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(soTransactionRepo.getSoTransactionDTOsBy(137L, 100L)).thenReturn(Stream.of(line(200L)));

        service.startRequest(context, 100L);

        assertEquals(2, header.getStatus());
        verify(soHeaderRepo).save(header);
        if (policy.equals("AUTO")) {
            verify(inventoryReservations).reserve(eq(context), eq("SO-001"), anyList());
        } else {
            verifyNoInteractions(items, sites, warehouses, inventoryReservations);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"NONE", "MANUAL"})
    void unreservedSoStillRejectsInvalidLocalQuantityWithoutContactingInventory(String policy) {
        SoTransactionDTO row = line(200L);
        row.setQuantity(BigDecimal.ZERO);
        BusinessException failure = assertThrows(BusinessException.class, () ->
                service.processSoTransactionWithWarehouse(context, header(policy), List.of(row), false));
        assertEquals("3209", failure.getCode());
        verifyNoInteractions(items, sites, warehouses, inventoryReservations, workflowService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"NONE", "MANUAL"})
    void unreservedSoSaveFailureCompensatesWorkflowWithoutCallingInventory(String policy) {
        SoHeader header = header(policy);
        when(soHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(soTransactionRepo.getSoTransactionDTOsBy(137L, 100L)).thenReturn(Stream.of(line(200L)));
        doThrow(new IllegalStateException("Synthetic save failure")).when(soHeaderRepo).save(header);

        assertThrows(BusinessException.class, () -> service.startRequest(context, 100L));

        verify(workflowService).cancelRequest(eq(context), eq(100L), anyString(), eq("SO"));
        verifyNoInteractions(items, sites, warehouses, inventoryReservations);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sourceStorageDimensionIsNotSilentlyDroppedBeforeInventoryChecksTheStock(boolean useId) {
        stubMasterData();
        site.setIsLocation(true);
        SoTransactionDTO row = line(200L);
        if (useId) {
            row.setLocationId(40L);
        } else {
            row.setLocationCode("BIN-A");
        }
        service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(row), false);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BaseTransactionDTO>> payload = ArgumentCaptor.forClass(List.class);
        verify(inventoryReservations).reserve(eq(context), eq("SO-001"), payload.capture());
        assertEquals(row.getLocationId(), payload.getValue().getFirst().getLocationId());
        assertEquals(row.getLocationCode(), payload.getValue().getFirst().getLocationCode());
    }

    @Test
    void wrongWarehouseSiteIsReportedBeforeSendingToInventory() {
        stubMasterData();
        warehouse.setSiteId(999L);
        warehouse.setSiteCode("SITE-OTHER");
        site.setIsLocation(true);
        BusinessException failure = assertThrows(BusinessException.class, () ->
                service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(line(200L)), false));
        assertEquals("3205", failure.getCode());
        assertEquals("SITE-OTHER", failure.getArgs()[8]);
        verifyNoInteractions(inventoryReservations);
    }

    @Test
    void changedConfigurationDoesNotBlockReleasingAnOldSoReservation() {
        stubMasterData();
        site.setIsLocation(true);
        warehouse.setMaxLocationType("rack");
        service.processSoTransactionWithWarehouse(context, header("AUTO"), List.of(line(200L)), true);
        verify(inventoryReservations).release(eq(context), eq("SO-001"), anyList());
    }

    @Test
    void submissionStateErrorIdentifiesTheSoBeforeAnyRemoteOperation() {
        SoHeader header = header("AUTO");
        header.setStatus(1);
        when(soHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        BusinessException failure = assertThrows(BusinessException.class, () -> service.startRequest(context, 100L));
        assertEquals("3210", failure.getCode());
        assertEquals("SO-001", failure.getArgs()[0]);
        verifyNoInteractions(soTransactionRepo, items, sites, warehouses, workflowService, inventoryReservations);
    }

    @Test
    void emptySoErrorNamesTheDocumentWithoutOpeningWorkflow() {
        SoHeader header = header("AUTO");
        when(soHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(soTransactionRepo.getSoTransactionDTOsBy(137L, 100L)).thenReturn(Stream.empty());
        BusinessException failure = assertThrows(BusinessException.class, () -> service.startRequest(context, 100L));
        assertEquals("3211", failure.getCode());
        assertEquals("SO-001", failure.getArgs()[0]);
        verifyNoInteractions(items, sites, warehouses, workflowService, inventoryReservations);
    }

    private void stubMasterData() {
        when(items.getMapByIds(context, Set.of(10L))).thenReturn(Map.of(
                10L, ItemDTO.builder().id(10L).code("TPS-000377").name("Komucha cam đào sả").unit("CHAI").status(1).build()));
        site = SiteDTO.builder().id(20L).code("06QTGINZA").name("Ginza").status(1).isLocation(false).build();
        warehouse = WarehouseDTO.builder().id(30L).siteId(20L).siteCode("06QTGINZA")
                .code("MLBEP0101").name("Kho bếp").status(1).build();
        when(sites.getMapByIds(context, Set.of(20L))).thenReturn(Map.of(20L, site));
        when(warehouses.getMapByIds(context, Set.of(30L))).thenReturn(Map.of(30L, warehouse));
    }

    private SoHeader header(String policy) {
        boolean isKeepStock = "AUTO".equalsIgnoreCase(policy);
        return SoHeader.builder().id(100L).companyId(137L).code("SO-001").name("Sales order")
                .status(5).isKeepStock(isKeepStock).configs(Map.of("policy", policy)).build();
    }

    private SoTransactionDTO line(Long id) {
        return SoTransactionDTO.builder().id(id).code("SO-001-" + id).itemId(10L).siteId(20L).warehouseId(30L)
                .unit("CHAI").quantity(BigDecimal.TEN).status(1).build();
    }
}
