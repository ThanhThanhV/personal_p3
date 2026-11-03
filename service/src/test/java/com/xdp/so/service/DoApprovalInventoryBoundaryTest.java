package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAllocationAPI;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.service.base.BaseRefUsageService.ActionType;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.workflow.sdk.service.WorkflowService;
import com.xdp.so.dto.request.WorkflowRequest;
import com.xdp.so.intergration.InventoryProcess;
import com.xdp.so.model.DoHeader;
import com.xdp.so.repository.DoHeaderRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoApprovalInventoryBoundaryTest {
    @Mock private DoHeaderRepo doHeaderRepo;
    @Mock private InventoryProcess inventoryProcess;
    @Mock private LogSyncDataService logSyncDataService;
    @Mock private DoTransactionRepo doTransactionRepo;
    @Mock private SupportService supportService;
    @Mock private WorkflowService workflowService;
    @Mock private SharedItemWarehouseAllocationAPI warehouseApi;
    @Mock private com.xdp.so.intergration.DoInventoryReservationClient doInventoryReservations;
    @Spy @InjectMocks private DoHeaderService service;

    @Test
    void approvedDoIsSavedWithoutPublishingInventoryOrWritingSyncLogs() {
        DoHeader header = DoHeader.builder().id(100L).companyId(137L).code("DO-001")
                .transType("GI-SO").status(2).build();
        WorkflowRequest request = new WorkflowRequest();
        request.setRootId(100L);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));

        service.finishRequest(RequestContext.of(137L, "tester"), 1, request);

        assertEquals(1, header.getStatus());
        verify(doHeaderRepo).save(header);
        verifyNoInteractions(inventoryProcess, logSyncDataService);
    }
    @Test
    void startingDoKeepsReferenceUsageAndWorkflowWithoutReservingWarehouseStock() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_NEW);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(doHeaderRepo.save(header)).thenReturn(header);
        when(doTransactionRepo.getByHeaderId(137L, 100L)).thenReturn(Stream.of(new DoTransactionDTO()));
        doReturn(Map.of()).when(service).handleRefUsage(context, "GI-SO", "DO-001", 100L,
                ActionType.SAVE, false);

        service.startRequest(context, 100L);

        assertEquals(ApplicationConstants.STATUS_PENDING, header.getStatus());
        verify(service).handleRefUsage(context, "GI-SO", "DO-001", 100L, ActionType.SAVE, false);
        verify(workflowService).startRequest(any(), anyLong(), anyString(), anyString(), any(), any());
        verify(service, never()).processDoTransactionWithWarehouse(any(), any(), any(), anyBoolean());
        verifyNoInteractions(warehouseApi, inventoryProcess);
    }

    @Test
    void cancellingDoReleasesReferenceUsageWithoutReleasingSoReservation() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_PENDING);
        WorkflowRequest request = new WorkflowRequest();
        request.setRootId(100L);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        doReturn(Map.of()).when(service).handleRefUsage(context, "GI-SO", "DO-001", 100L,
                ActionType.CANCEL, false);

        service.cancelRequest(context, ApplicationConstants.STATUS_CANCELLED, request);

        assertEquals(ApplicationConstants.STATUS_CANCELLED, header.getStatus());
        verify(workflowService).cancelRequest(any(), anyLong(), anyString(), anyString());
        verify(service).handleRefUsage(context, "GI-SO", "DO-001", 100L, ActionType.CANCEL, false);
        verifyNoInteractions(doTransactionRepo, warehouseApi, inventoryProcess);
    }

    @Test
    void failedDoSaveCompensatesWorkflowAndReferenceUsageWithoutWarehouseCalls() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_NEW);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(doTransactionRepo.getByHeaderId(137L, 100L)).thenReturn(Stream.of(new DoTransactionDTO()));
        when(doHeaderRepo.save(header)).thenThrow(new IllegalStateException("save failed"));
        doReturn(Map.of()).when(service).handleRefUsage(any(), anyString(), anyString(), anyLong(), any(),
                anyBoolean());

        assertThrows(BusinessException.class, () -> service.startRequest(context, 100L));

        verify(service).handleRefUsage(context, "GI-SO", "DO-001", 100L, ActionType.CANCEL, false);
        verify(workflowService).cancelRequest(any(), anyLong(), anyString(), anyString());
        verifyNoInteractions(warehouseApi, inventoryProcess);
    }

    @Test
    void legacyDoWarehouseEntryPointIsDisabledForBothDirections() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_PENDING);

        service.processDoTransactionWithWarehouse(context, header, List.of(new DoTransactionDTO()), false);
        service.processDoTransactionWithWarehouse(context, header, List.of(new DoTransactionDTO()), true);

        verifyNoInteractions(warehouseApi, doTransactionRepo, workflowService, inventoryProcess);
    }

    @Test
    void startingDoWithKeepStockCallsInventoryReservation() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_NEW);
        header.setIsKeepStock(true);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(doHeaderRepo.save(header)).thenReturn(header);
        when(doTransactionRepo.getByHeaderId(137L, 100L)).thenReturn(Stream.of(new DoTransactionDTO()));
        doReturn(Map.of()).when(service).handleRefUsage(context, "GI-SO", "DO-001", 100L,
                ActionType.SAVE, false);

        service.startRequest(context, 100L);

        assertEquals(ApplicationConstants.STATUS_PENDING, header.getStatus());
        verify(doInventoryReservations).reserve(any(), any(), any());
    }

    @Test
    void cancellingDoWithKeepStockReleasesInventoryReservation() {
        RequestContext context = RequestContext.of(137L, "tester");
        DoHeader header = doHeader(ApplicationConstants.STATUS_PENDING);
        header.setIsKeepStock(true);
        WorkflowRequest request = new WorkflowRequest();
        request.setRootId(100L);
        when(doHeaderRepo.findByCompanyIdAndId(137L, 100L)).thenReturn(Optional.of(header));
        when(doTransactionRepo.getByHeaderId(137L, 100L)).thenReturn(Stream.of(new DoTransactionDTO()));
        doReturn(Map.of()).when(service).handleRefUsage(context, "GI-SO", "DO-001", 100L,
                ActionType.CANCEL, false);

        service.cancelRequest(context, ApplicationConstants.STATUS_CANCELLED, request);

        assertEquals(ApplicationConstants.STATUS_CANCELLED, header.getStatus());
        verify(doInventoryReservations).release(any(), any(), any());
    }

    private DoHeader doHeader(int status) {
        return DoHeader.builder().id(100L).companyId(137L).code("DO-001").name("Delivery order")
                .transType("GI-SO").status(status).build();
    }

}
