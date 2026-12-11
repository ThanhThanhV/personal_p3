package com.xdp.condition.sdk.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.CategoryDetailsDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.shared.CategorySharedService;
import com.xdp.md.sdk.shared.ItemSharedService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConditionMdItemCatalogTest {

    @Mock
    private ItemSharedService itemSharedService;
    @Mock
    private CategorySharedService categorySharedService;

    private ConditionMdItemCatalog catalog;
    private final RequestContext context = RequestContext.of(137L, "tester");

    @BeforeEach
    void setUp() {
        catalog = new ConditionMdItemCatalog(itemSharedService, categorySharedService);
    }

    @Test
    void activeItemsByIdsSanitizesFiltersInactiveAndBatchesByFiveHundred() {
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

        Map<Long, ItemDTO> result = catalog.activeItemsByIds(context, input);

        assertEquals(260, result.size());
        assertTrue(result.containsKey(1L));
        assertTrue(!result.containsKey(2L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Long>> captor = ArgumentCaptor.forClass(Set.class);
        verify(itemSharedService, times(2)).findMapByIds(eq(137L), eq("tester"), captor.capture());
        assertEquals(500, captor.getAllValues().get(0).size());
        assertEquals(20, captor.getAllValues().get(1).size());
    }

    @Test
    void activeItemsByIdsSkipsRemoteCallWhenEmpty() {
        Set<Long> invalid = new HashSet<>();
        invalid.add(null);
        invalid.add(-1L);

        assertTrue(catalog.activeItemsByIds(context, invalid).isEmpty());
        verifyNoInteractions(itemSharedService);
    }

    @Test
    void findByCodeWithGoodsGroupAllowsInactiveAndResolvesGroupCodeWhenMissing() {
        ItemDTO inactive = ItemDTO.builder().id(10L).code("IT-10").status(0).goodsGroupId(99L).build();
        when(itemSharedService.findMapByCodes(137L, "tester", Set.of("IT-10")))
                .thenReturn(Map.of("IT-10", inactive));
        CategoryDetailsDTO group = new CategoryDetailsDTO();
        group.setId(99L);
        group.setCode("GG-99");
        when(categorySharedService.findMapByIds(137L, "tester", Set.of(99L)))
                .thenReturn(Map.of(99L, group));

        ItemDTO found = catalog.findByCodeWithGoodsGroup(context, " IT-10 ");

        assertNotNull(found);
        assertEquals("GG-99", found.getGoodsGroupCode());
        assertEquals(0, found.getStatus());
    }

    @Test
    void findByCodeWithGoodsGroupSkipsCategoryLookupWhenAlreadyPresentOrBlankCode() {
        assertNull(catalog.findByCodeWithGoodsGroup(context, "   "));
        assertNull(catalog.findByCodeWithGoodsGroup(context, "X".repeat(129)));
        verifyNoInteractions(itemSharedService, categorySharedService);

        ItemDTO withGroup = ItemDTO.builder().id(11L).code("IT-11").status(1)
                .goodsGroupId(99L).goodsGroupCode("GG-EXISTING").build();
        when(itemSharedService.findMapByCodes(137L, "tester", Set.of("IT-11")))
                .thenReturn(Map.of("IT-11", withGroup));

        ItemDTO found = catalog.findByCodeWithGoodsGroup(context, "IT-11");
        assertNotNull(found);
        assertEquals("GG-EXISTING", found.getGoodsGroupCode());
        verifyNoInteractions(categorySharedService);
    }
}
