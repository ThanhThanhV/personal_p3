package com.xdp.so.intergration;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.md.sdk.shared.CategorySharedService;
import com.xdp.md.sdk.shared.ItemSharedService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MdItemCatalogTest {

    @Mock
    private ItemSharedService itemSharedService;
    @Mock
    private CategorySharedService categorySharedService;

    private MdItemCatalog catalog;
    private final RequestContext context = RequestContext.of(137L, "tester");

    @BeforeEach
    void setUp() {
        catalog = new MdItemCatalog(itemSharedService, categorySharedService);
    }

    @Test
    void itemsByIdsSanitizesAndBatchesByFiveHundred() {
        Set<Long> input = new LinkedHashSet<>();
        input.add(null);
        input.add(-1L);
        input.add(0L);
        for (long i = 1; i <= 520; i++) {
            input.add(i);
        }

        when(itemSharedService.findMapByIds(eq(137L), eq("tester"), anySet())).thenAnswer(call -> {
            Set<Long> batch = call.getArgument(2);
            Map<Long, ItemDTO> map = new HashMap<>();
            for (Long id : batch) {
                map.put(id, ItemDTO.builder().id(id).code("IT-" + id).status(id % 2 == 0 ? 0 : 1).build());
            }
            return map;
        });

        Map<Long, ItemDTO> all = catalog.itemsByIds(context, input);
        assertEquals(520, all.size());
        assertEquals(0, all.get(2L).getStatus());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Long>> captor = ArgumentCaptor.forClass(Set.class);
        verify(itemSharedService, times(2)).findMapByIds(eq(137L), eq("tester"), captor.capture());
        assertEquals(500, captor.getAllValues().get(0).size());
        assertEquals(20, captor.getAllValues().get(1).size());
    }

    @Test
    void activeItemsByIdsKeepsOnlyActiveStatusAndSkipsEmptyInput() {
        Set<Long> invalid = new HashSet<>();
        invalid.add(null);
        invalid.add(-5L);
        assertTrue(catalog.activeItemsByIds(context, invalid).isEmpty());
        verifyNoInteractions(itemSharedService);

        when(itemSharedService.findMapByIds(137L, "tester", Set.of(1L, 2L))).thenReturn(new HashMap<>(Map.of(
                1L, ItemDTO.builder().id(1L).code("A").status(1).build(),
                2L, ItemDTO.builder().id(2L).code("B").status(0).build()
        )));

        Map<Long, ItemDTO> active = catalog.activeItemsByIds(context, Set.of(1L, 2L));
        assertEquals(1, active.size());
        assertTrue(active.containsKey(1L));
        assertFalse(active.containsKey(2L));
    }

    @Test
    void itemsByCodesTrimsAndDropsBlankOrOverlongCodes() {
        Set<String> input = new HashSet<>();
        input.add(null);
        input.add("   ");
        input.add("X".repeat(129));
        input.add(" IT-01 ");

        ItemDTO item = ItemDTO.builder().id(1L).code("IT-01").status(0).build();
        when(itemSharedService.findMapByCodes(137L, "tester", Set.of("IT-01")))
                .thenReturn(Map.of("IT-01", item));

        Map<String, ItemDTO> result = catalog.itemsByCodes(context, input);
        assertEquals(1, result.size());
        assertEquals(0, result.get("IT-01").getStatus());
        verify(itemSharedService).findMapByCodes(137L, "tester", Set.of("IT-01"));
    }

    @Test
    void convertAllHandlesForwardReverseAndTransitiveActiveExchanges() {
        ItemDTO item = ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS").rate(BigDecimal.TEN).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BOX").rate(new BigDecimal("5")).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("INACTIVE").toUnit("PCS").rate(new BigDecimal("99")).status(0).build()
                ))
                .build();

        Map<String, BigDecimal> fromBox = MdItemCatalog.convertAll(item, "BOX", new BigDecimal("2"));
        assertEquals(0, new BigDecimal("20").compareTo(fromBox.get("PCS")));
        assertEquals(0, new BigDecimal("0.4").compareTo(fromBox.get("PALLET")));
        assertFalse(fromBox.containsKey("INACTIVE"));

        Map<String, BigDecimal> fromPallet = MdItemCatalog.convertAll(item, "PALLET", BigDecimal.ONE);
        assertEquals(0, new BigDecimal("50").compareTo(fromPallet.get("PCS")));
    }
}
