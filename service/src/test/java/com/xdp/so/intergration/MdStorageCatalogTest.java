package com.xdp.so.intergration;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.md.sdk.dto.WarehouseDTO;
import com.xdp.md.sdk.shared.SiteSharedService;
import com.xdp.md.sdk.shared.WarehouseSharedService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MdStorageCatalogTest {

    @Mock
    private SiteSharedService siteSharedService;
    @Mock
    private WarehouseSharedService warehouseSharedService;

    private MdStorageCatalog catalog;
    private final RequestContext context = RequestContext.of(137L, "tester");

    @BeforeEach
    void setUp() {
        catalog = new MdStorageCatalog(siteSharedService, warehouseSharedService);
    }

    @Test
    void sitesByIdsSanitizesInvalidIdsAndKeepsAllStatuses() {
        Set<Long> input = new HashSet<>();
        input.add(null);
        input.add(-1L);
        input.add(0L);
        input.add(10L);
        input.add(20L);

        SiteDTO active = SiteDTO.builder().id(10L).code("S-ACT").status(1).build();
        SiteDTO inactive = SiteDTO.builder().id(20L).code("S-INACT").status(0).build();
        when(siteSharedService.findMapByIds(137L, "tester", Set.of(10L, 20L)))
                .thenReturn(Map.of(10L, active, 20L, inactive));

        Map<Long, SiteDTO> result = catalog.sitesByIds(context, input);

        assertEquals(2, result.size());
        assertEquals(1, result.get(10L).getStatus());
        assertEquals(0, result.get(20L).getStatus());
        verify(siteSharedService).findMapByIds(137L, "tester", Set.of(10L, 20L));
    }

    @Test
    void sitesByIdsSkipsRemoteCallWhenNoPositiveIdsRemain() {
        Set<Long> input = new HashSet<>();
        input.add(null);
        input.add(-1L);
        input.add(0L);

        assertTrue(catalog.sitesByIds(context, input).isEmpty());
        assertTrue(catalog.sitesByIds(context, null).isEmpty());
        verifyNoInteractions(siteSharedService);
    }

    @Test
    void sitesByCodesTrimsDropsBlankAndKeepsAllStatuses() {
        Set<String> input = new HashSet<>();
        input.add(null);
        input.add("");
        input.add("   ");
        input.add(" SITE-1 ");
        input.add("SITE-0");

        SiteDTO active = SiteDTO.builder().id(1L).code("SITE-1").status(1).build();
        SiteDTO inactive = SiteDTO.builder().id(2L).code("SITE-0").status(0).build();
        when(siteSharedService.findMapByCodes(137L, "tester", Set.of("SITE-1", "SITE-0")))
                .thenReturn(Map.of("SITE-1", active, "SITE-0", inactive));

        Map<String, SiteDTO> result = catalog.sitesByCodes(context, input);

        assertEquals(2, result.size());
        assertEquals(1, result.get("SITE-1").getStatus());
        assertEquals(0, result.get("SITE-0").getStatus());
    }

    @Test
    void sitesByCodesSkipsRemoteCallWhenOnlyBlankCodesProvided() {
        Set<String> input = new HashSet<>();
        input.add(null);
        input.add("  ");

        assertTrue(catalog.sitesByCodes(context, input).isEmpty());
        verifyNoInteractions(siteSharedService);
    }

    @Test
    void warehousesByIdsBatchesOverThousandEntriesAndKeepsAllStatuses() {
        Set<Long> ids = new LinkedHashSet<>();
        for (long i = 1; i <= 1050; i++) {
            ids.add(i);
        }
        when(warehouseSharedService.findMapByIds(eq(137L), eq("tester"), anySet())).thenAnswer(call -> {
            Set<Long> batch = call.getArgument(2);
            return batch.stream().collect(Collectors.toMap(
                    id -> id,
                    id -> WarehouseDTO.builder().id(id).code("WH-" + id).status(id % 2 == 0 ? 0 : 1).build()));
        });

        Map<Long, WarehouseDTO> result = catalog.warehousesByIds(context, ids);

        assertEquals(1050, result.size());
        assertEquals(1, result.get(1L).getStatus());
        assertEquals(0, result.get(2L).getStatus());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Long>> captor = ArgumentCaptor.forClass(Set.class);
        verify(warehouseSharedService, times(2)).findMapByIds(eq(137L), eq("tester"), captor.capture());
        assertEquals(1000, captor.getAllValues().get(0).size());
        assertEquals(50, captor.getAllValues().get(1).size());
    }

    @Test
    void warehousesByCodesTrimsBatchesAndKeepsAllStatuses() {
        Set<String> codes = new LinkedHashSet<>();
        for (int i = 1; i <= 1005; i++) {
            codes.add(" WH-" + i + " ");
        }
        codes.add("  ");
        codes.add(null);

        when(warehouseSharedService.findMapByCodes(eq(137L), eq("tester"), anySet())).thenAnswer(call -> {
            Set<String> batch = call.getArgument(2);
            return batch.stream().collect(Collectors.toMap(
                    c -> c,
                    c -> WarehouseDTO.builder().code(c).status(c.endsWith("-2") ? 0 : 1).build()));
        });

        Map<String, WarehouseDTO> result = catalog.warehousesByCodes(context, codes);

        assertEquals(1005, result.size());
        assertEquals(1, result.get("WH-1").getStatus());
        assertEquals(0, result.get("WH-2").getStatus());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<String>> captor = ArgumentCaptor.forClass(Set.class);
        verify(warehouseSharedService, times(2)).findMapByCodes(eq(137L), eq("tester"), captor.capture());
        assertEquals(1000, captor.getAllValues().get(0).size());
        assertEquals(5, captor.getAllValues().get(1).size());
    }
}
