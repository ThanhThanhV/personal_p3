package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.intergration.MdStorageCatalog;
import com.xdp.so.stavian.service.StaSoTransactionExtService;
import com.xdp.so.utils.ApplicationConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StavianSoTransactionExtensionTest {

    private StaSoTransactionExtService extService;
    private MdStorageCatalog mdStorageCatalog;
    private StavianSoTransactionExtension extension;
    private RequestContext context;

    @BeforeEach
    void setUp() {
        extService = mock(StaSoTransactionExtService.class);
        mdStorageCatalog = mock(MdStorageCatalog.class);
        extension = new StavianSoTransactionExtension(extService, mdStorageCatalog);
        context = RequestContext.builder().companyId(1L).requester("test").build();

        SiteDTO lotSite = new SiteDTO();
        lotSite.setCode("SITE-LOT");
        lotSite.setLotRequired(true);
        when(mdStorageCatalog.sitesByCodes(any(), any())).thenReturn(Map.of("SITE-LOT", lotSite));
    }

    private SoTransactionDTO createLineWithoutLot() {
        SoTransactionDTO t = new SoTransactionDTO();
        t.setId(101L);
        t.setSiteCode("SITE-LOT");
        t.setExtData(new HashMap<>());
        return t;
    }

    @Test
    void standardSoOnLotRequiredSiteFailsWithoutLotId() {
        SoHeaderDTO standardHeader = new SoHeaderDTO();
        standardHeader.setTrustedCrmSource(false);

        Map<Long, List<InfoMessageDTO>> infoMessages = new HashMap<>();
        extension.validateAll(context, standardHeader, List.of(createLineWithoutLot()), true, infoMessages);

        assertTrue(infoMessages.containsKey(101L));
        assertEquals("lotId", infoMessages.get(101L).getFirst().getField());
    }

    @Test
    void trustedCrmSoOnLotRequiredSiteSkipsLotIdCheck() {
        SoHeaderDTO crmHeader = new SoHeaderDTO();
        crmHeader.setTrustedCrmSource(true);

        Map<Long, List<InfoMessageDTO>> infoMessages = new HashMap<>();
        extension.validateAll(context, crmHeader, List.of(createLineWithoutLot()), true, infoMessages);

        assertFalse(infoMessages.containsKey(101L));
    }

    @Test
    void paddedSiteCodeStillMatchesTrimmedCatalogMap() {
        SoTransactionDTO paddedLine = createLineWithoutLot();
        paddedLine.setSiteCode(" SITE-LOT ");
        SoHeaderDTO standardHeader = new SoHeaderDTO();
        standardHeader.setTrustedCrmSource(false);

        Map<Long, List<InfoMessageDTO>> infoMessages = new HashMap<>();
        extension.validateAll(context, standardHeader, List.of(paddedLine), true, infoMessages);

        assertTrue(infoMessages.containsKey(101L));
        assertEquals("lotId", infoMessages.get(101L).getFirst().getField());
    }
}
