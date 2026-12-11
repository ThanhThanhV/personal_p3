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
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void itemsWithDetailsByIdsFiltersInactiveExchangesLikeLegacyInvRepo() {
        ItemDTO item = ItemDTO.builder().id(10L).code("IT-10").unit("PCS").status(1).build();
        when(itemSharedService.findMapByIds(137L, "tester", Set.of(10L)))
                .thenReturn(new HashMap<>(Map.of(10L, item)));
        when(itemSharedService.findExchangeMapByItemIds(137L, "tester", Set.of(10L))).thenReturn(Map.of(10L, List.of(
                ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS").rate(BigDecimal.TEN).status(1).build(),
                ItemExchangeDTO.builder().fromUnit("OLD").toUnit("PCS").rate(BigDecimal.ONE).status(0).build()
        )));

        Map<Long, ItemDTO> enriched = catalog.itemsWithDetailsByIds(context, Set.of(10L));

        assertEquals(1, enriched.get(10L).getExchanges().size());
        assertEquals("BOX", enriched.get(10L).getExchanges().getFirst().getFromUnit());
    }

    @Test
    void convertAllMatchesLegacyUnitConverterOnForwardMultiHopNormalizedEmptyNullAndInvalidRates() {
        ItemDTO mdItem = ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        ItemExchangeDTO.builder().fromUnit(" box ").toUnit("pcs").rate(BigDecimal.TEN).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BOX").rate(new BigDecimal("5")).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("ZERO").toUnit("PCS").rate(BigDecimal.ZERO).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("NEG").toUnit("PCS").rate(new BigDecimal("-2")).status(1).build()
                ))
                .build();
        com.xdp.scm_inv.sdk.dto.ItemDTO invItem = com.xdp.scm_inv.sdk.dto.ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit(" box ").toUnit("pcs").rate(BigDecimal.TEN).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BOX").rate(new BigDecimal("5")).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("ZERO").toUnit("PCS").rate(BigDecimal.ZERO).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("NEG").toUnit("PCS").rate(new BigDecimal("-2")).status(1).build()
                ))
                .build();

        assertEquals(
                com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invItem, " box ", new BigDecimal("2")),
                MdItemCatalog.convertAll(mdItem, " box ", new BigDecimal("2")));
        assertEquals(
                com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invItem, "PALLET", BigDecimal.ONE),
                MdItemCatalog.convertAll(mdItem, "PALLET", BigDecimal.ONE));
        assertEquals(
                com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invItem, "PCS", BigDecimal.TEN),
                MdItemCatalog.convertAll(mdItem, "PCS", BigDecimal.TEN));

        // Empty and null exchanges
        ItemDTO mdEmpty = ItemDTO.builder().unit("PCS").exchanges(List.of()).build();
        com.xdp.scm_inv.sdk.dto.ItemDTO invEmpty = com.xdp.scm_inv.sdk.dto.ItemDTO.builder().unit("PCS").exchanges(List.of()).build();
        assertEquals(
                com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invEmpty, "pcs", BigDecimal.ONE),
                MdItemCatalog.convertAll(mdEmpty, "pcs", BigDecimal.ONE));

        ItemDTO mdNull = ItemDTO.builder().unit("PCS").exchanges(null).build();
        com.xdp.scm_inv.sdk.dto.ItemDTO invNull = com.xdp.scm_inv.sdk.dto.ItemDTO.builder().unit("PCS").exchanges(null).build();
        assertEquals(
                com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invNull, "PCS", BigDecimal.ONE),
                MdItemCatalog.convertAll(mdNull, "PCS", BigDecimal.ONE));
    }

    @Test
    void convertAllIgnoresInactiveExchangesAndMatchesAmbiguousPathFailure() {
        ItemDTO withInactive = ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS").rate(BigDecimal.TEN).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("INACTIVE").toUnit("PCS").rate(new BigDecimal("99")).status(0).build()
                ))
                .build();
        Map<String, BigDecimal> converted = MdItemCatalog.convertAll(withInactive, "INACTIVE", BigDecimal.ONE);
        assertFalse(converted.containsKey("PCS"));

        ItemDTO mdAmbiguous = ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BOX").rate(new BigDecimal("5")).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BAG").rate(new BigDecimal("4")).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS").rate(BigDecimal.TEN).status(1).build(),
                        ItemExchangeDTO.builder().fromUnit("BAG").toUnit("PCS").rate(BigDecimal.TEN).status(1).build()
                ))
                .build();
        com.xdp.scm_inv.sdk.dto.ItemDTO invAmbiguous = com.xdp.scm_inv.sdk.dto.ItemDTO.builder()
                .unit("PCS")
                .exchanges(List.of(
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BOX").rate(new BigDecimal("5")).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("PALLET").toUnit("BAG").rate(new BigDecimal("4")).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS").rate(BigDecimal.TEN).status(1).build(),
                        com.xdp.scm_inv.sdk.dto.ItemExchangeDTO.builder().fromUnit("BAG").toUnit("PCS").rate(new BigDecimal("10")).status(1).build()
                ))
                .build();

        assertThrows(IllegalArgumentException.class,
                () -> com.xdp.scm_inv.sdk.utils.UnitConverter.convertAll(invAmbiguous, "PALLET", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> MdItemCatalog.convertAll(mdAmbiguous, "PALLET", BigDecimal.ONE));
    }
}
