package com.xdp.so.controller;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.request.SoRequest;
import com.xdp.so.dto.response.SoResponse;
import com.xdp.so.service.SoHeaderService;
import com.xdp.so.service.SyncProdRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SoHeaderControllerAuthTest {

    private SoHeaderService soHeaderService;
    private SyncProdRequestService syncProdRequestService;
    private SoHeaderController controller;

    @BeforeEach
    void setUp() throws Exception {
        soHeaderService = mock(SoHeaderService.class);
        syncProdRequestService = mock(SyncProdRequestService.class);
        controller = new SoHeaderController(soHeaderService, syncProdRequestService);
        Field field = SoHeaderController.class.getDeclaredField("expectedInternalKey");
        field.setAccessible(true);
        field.set(controller, "scm-so-secret-123");
        when(soHeaderService.createV2(any(RequestContext.class), any(SoRequest.class)))
                .thenReturn(new SoResponse());
    }

    @Test
    void unauthenticatedCallerClaimingCrmHasTrustedFlagFalse() {
        SoRequest request = new SoRequest();
        SoHeaderDTO header = new SoHeaderDTO();
        header.setSourceSystem("CRM");
        request.setHeader(header);

        // Caller without key
        controller.createV2(1L, "user1", null, request);

        ArgumentCaptor<SoRequest> captor = ArgumentCaptor.forClass(SoRequest.class);
        verify(soHeaderService).createV2(any(), captor.capture());
        assertFalse(captor.getValue().getHeader().isTrustedCrmSource());
    }

    @Test
    void callerWithInvalidKeyClaimingCrmHasTrustedFlagFalse() {
        SoRequest request = new SoRequest();
        SoHeaderDTO header = new SoHeaderDTO();
        header.setSourceSystem("CRM");
        request.setHeader(header);

        // Caller with wrong key
        controller.createV2(1L, "user1", "wrong-key", request);

        ArgumentCaptor<SoRequest> captor = ArgumentCaptor.forClass(SoRequest.class);
        verify(soHeaderService).createV2(any(), captor.capture());
        assertFalse(captor.getValue().getHeader().isTrustedCrmSource());
    }

    @Test
    void callerWithValidKeyAndCrmSourceHasTrustedFlagTrue() {
        SoRequest request = new SoRequest();
        request.setSourceSystem("CRM");
        SoHeaderDTO header = new SoHeaderDTO();
        request.setHeader(header);

        // Caller with valid internal key
        controller.createV2(1L, "user1", "scm-so-secret-123", request);

        ArgumentCaptor<SoRequest> captor = ArgumentCaptor.forClass(SoRequest.class);
        verify(soHeaderService).createV2(any(), captor.capture());
        assertTrue(captor.getValue().getHeader().isTrustedCrmSource());
    }

    @Test
    void callerWithValidKeyAndDefaultScmSoKeyHasTrustedFlagTrue() {
        SoRequest request = new SoRequest();
        SoHeaderDTO header = new SoHeaderDTO();
        header.setSourceSystem("CRM");
        request.setHeader(header);

        // Caller with default "scm-so" key
        controller.createV2(1L, "user1", "scm-so", request);

        ArgumentCaptor<SoRequest> captor = ArgumentCaptor.forClass(SoRequest.class);
        verify(soHeaderService).createV2(any(), captor.capture());
        assertTrue(captor.getValue().getHeader().isTrustedCrmSource());
    }

    @Test
    void callerWithValidKeyButNotCrmHasTrustedFlagFalse() {
        SoRequest request = new SoRequest();
        SoHeaderDTO header = new SoHeaderDTO();
        request.setHeader(header);

        controller.createV2(1L, "user1", "scm-so", request);

        ArgumentCaptor<SoRequest> captor = ArgumentCaptor.forClass(SoRequest.class);
        verify(soHeaderService).createV2(any(), captor.capture());
        assertFalse(captor.getValue().getHeader().isTrustedCrmSource());
    }
}
