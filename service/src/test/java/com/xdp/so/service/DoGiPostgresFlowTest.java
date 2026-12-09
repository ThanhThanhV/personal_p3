package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "DO_GI_TEST_PG_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/scm_do_gi_test")
class DoGiPostgresFlowTest {
    private final RequestContext context = RequestContext.of(137L, "do-gi-postgres-test");

    @Test
    void twoConcurrentIssuesCannotBothConsumeTheSameRemainingDoQuantity() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport();
             ExecutorService workers = Executors.newFixedThreadPool(2)) {
            seed(db);
            DoGiRefUsageService service = db.usageService(items());
            CountDownLatch start = new CountDownLatch(1);
            Future<String> first = workers.submit(() -> recordAfterStart(service, start, "GI-RACE-A"));
            Future<String> second = workers.submit(() -> recordAfterStart(service, start, "GI-RACE-B"));
            start.countDown();

            List<String> results = List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter("OK"::equals).count());
            assertEquals(1, results.stream().filter("9302"::equals).count());
            BigDecimal used = db.inTransaction(em -> {
                try (Stream<InventoryUsageSummary> rows = db.usages.sumDoGiUsage(
                        137L, Set.of(200L), Set.of("DO-001"))) {
                    return rows.map(InventoryUsageSummary::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                }
            });
            assertEquals(0, used.compareTo(new BigDecimal("6")));
        }
    }

    @Test
    void rolledBackRecordDoesNotConsumeTheDoOrLeaveAUsageRow() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport()) {
            seed(db);
            DoGiRefUsageService service = db.usageService(items());
            db.transaction.executeWithoutResult(status -> {
                service.recordDoGiUsages(context, List.of(request("GI-ROLLBACK", "100")));
                status.setRollbackOnly();
            });
            assertEquals(Long.valueOf(0), db.<Long>inTransaction(em -> db.usages.count()));
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.headers.searchForRef(
                    137L, "#", true, PageRequest.of(0, 10)).getTotalElements()));
        }
    }

    @Test
    void projectionPaginationAndSourceUsageIgnoreOtherTenantsAndContradictorySourcePairs() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport()) {
            seed(db);
            seedAdditionalDo(db, 137L, 202L, 300L, "DO-002");
            seedAdditionalDo(db, 137L, 203L, 400L, "DO-003");
            seedAdditionalDo(db, 138L, 201L, 200L, "DO-001");
            db.inTransaction(em -> {
                em.persist(DoTransaction.builder().id(999L).companyId(137L).headerId(201L).headerCode("DO-001")
                        .code("DO-DELETED-LINE").itemId(10L).siteId(20L).warehouseId(30L).unit("BOX")
                        .quantity(BigDecimal.TEN).status(0).build());
                RefUsageSoDTO foreign = request("GI-FOREIGN", "999");
                foreign.setBaseQuantity(new BigDecimal("9990"));
                foreign.setBaseUnit("PCS");
                em.persist(RefUsage.of(RequestContext.of(138L, "foreign"), foreign));
                RefUsageSoDTO wrongPair = request("GI-WRONG-PAIR", "999");
                wrongPair.setSourceCode("DO-002");
                wrongPair.setBaseQuantity(new BigDecimal("9990"));
                wrongPair.setBaseUnit("PCS");
                em.persist(RefUsage.of(context, wrongPair));
                return null;
            });

            Page<DoHeaderDTO> first = db.inTransaction(em -> db.headers.searchForRef(137L, "#", true,
                    PageRequest.of(0, 2)).map(DoHeaderDTO::toDTO));
            Page<DoHeaderDTO> second = db.inTransaction(em -> db.headers.searchForRef(137L, "#", true,
                    PageRequest.of(1, 2)).map(DoHeaderDTO::toDTO));
            assertEquals(3, first.getTotalElements());
            assertEquals(3, second.getTotalElements());
            assertEquals(List.of("DO-003", "DO-002"), first.map(DoHeaderDTO::getCode).getContent());
            assertEquals(List.of("DO-001"), second.map(DoHeaderDTO::getCode).getContent());
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.lines.search(
                    137L, 201L, null, null, null, true, 1, PageRequest.of(0, 1)).getTotalElements()));
            assertEquals(List.of(200L), db.inTransaction(em -> {
                try (Stream<DoTransactionDTO> rows = db.lines.getByIds(137L, Set.of(200L))) {
                    return rows.map(DoTransactionDTO::getId).toList();
                }
            }));
            assertEquals(List.of(200L), db.inTransaction(em -> {
                try (Stream<DoTransactionDTO> rows = db.lines.getByCodes(137L, Set.of("DO-001-1"))) {
                    return rows.map(DoTransactionDTO::getId).toList();
                }
            }));
            assertEquals(List.of(200L), db.inTransaction(em -> {
                try (Stream<DoTransactionDTO> rows = db.lines.getListDataByHeaderIds(
                        137L, null, Set.of(201L))) {
                    return rows.map(DoTransactionDTO::getId).toList();
                }
            }));
            assertEquals(List.of(200L), db.inTransaction(em -> {
                try (Stream<DoTransactionDTO> rows = db.lines.getListDataByTransactionIds(
                        137L, null, Set.of(200L, 999L))) {
                    return rows.map(DoTransactionDTO::getId).toList();
                }
            }));
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.headers.searchForRef(137L, "do-002", true,
                    PageRequest.of(0, 1)).getTotalElements()));
            BigDecimal used = db.inTransaction(em -> {
                try (Stream<InventoryUsageSummary> rows = db.usages.sumDoGiUsage(137L,
                        Set.of(200L, 300L), Set.of("DO-001", "DO-002"))) {
                    return rows.map(InventoryUsageSummary::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                }
            });
            assertEquals(0, used.signum());
        }
    }

    private String recordAfterStart(DoGiRefUsageService service, CountDownLatch start, String gi) throws Exception {
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent record start timed out");
        }
        try {
            service.recordDoGiUsages(context, List.of(request(gi, "60")));
            return "OK";
        } catch (BusinessException error) {
            return error.getCode();
        }
    }

    private void seedAdditionalDo(DoGiPostgresTestSupport db, Long companyId, Long headerId, Long lineId, String code) {
        Instant date = Instant.parse("2026-10-28T00:00:00Z");
        db.inTransaction(em -> {
            em.persist(DoHeader.builder().id(headerId).companyId(companyId).code(code).name("DO test")
                    .transDate(date).period("2026-10").currency("VND").exchangeRate(BigDecimal.ONE)
                    .createDate(date).status(1).build());
            em.persist(DoTransaction.builder().id(lineId).companyId(companyId).headerId(headerId).headerCode(code)
                    .code(code + "-1").itemId(10L).siteId(20L).warehouseId(30L).unit("BOX")
                    .quantity(BigDecimal.TEN).status(1).build());
            return null;
        });
    }

    @Test
    void nativeProjectionAndCountRunOnPostgresAndHideExhaustedDoAfterRealUsageRecord() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport()) {
            seed(db);
            DoGiRefUsageService service = db.usageService(items());
            RefUsageSoDTO first = request("GI-001", "40");
            RefUsageSoDTO checked = service.validateDoGiUsages(context, List.of(first)).getFirst();
            assertEquals(0, checked.getQuantity().compareTo(new BigDecimal("4")));
            service.recordDoGiUsages(context, List.of(first));
            service.recordDoGiUsages(context, List.of(first));
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.usages.count()));

            Page<DoHeaderDTO> partial = db.inTransaction(em -> db.headers.searchForRef(137L, "#", true,
                    PageRequest.of(0, 1)).map(DoHeaderDTO::toDTO));
            assertEquals(1, partial.getTotalElements());
            assertEquals("DO-001", partial.getContent().getFirst().getCode());
            assertEquals("DO test", partial.getContent().getFirst().getName());
            assertEquals(Instant.parse("2026-10-28T00:00:00Z"), partial.getContent().getFirst().getTransDate());
            assertEquals(137L, partial.getContent().getFirst().getCompanyId());

            service.recordDoGiUsages(context, List.of(request("GI-002", "60")));
            assertTrue(db.<Boolean>inTransaction(em -> db.headers.searchForRef(137L, "#", true,
                    PageRequest.of(0, 10)).isEmpty()));
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.headers.searchForRef(137L, "#", false,
                    PageRequest.of(0, 10)).getTotalElements()));
            assertThrows(BusinessException.class,
                    () -> service.recordDoGiUsages(context, List.of(request("GI-003", "1"))));

            service.releaseDoGiUsages(context, List.of(checked));
            service.releaseDoGiUsages(context, List.of(checked));
            assertEquals(Long.valueOf(1), db.<Long>inTransaction(em -> db.headers.searchForRef(137L, "#", true,
                    PageRequest.of(0, 10)).getTotalElements()));
            BigDecimal used = db.inTransaction(em -> {
                try (Stream<InventoryUsageSummary> rows = db.usages.sumDoGiUsage(
                        137L, Set.of(200L), Set.of("DO-001"))) {
                    return rows.map(InventoryUsageSummary::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                }
            });
            assertEquals(0, used.compareTo(new BigDecimal("6")));
        }
    }

    private void seed(DoGiPostgresTestSupport db) {
        Instant date = Instant.parse("2026-10-28T00:00:00Z");
        db.inTransaction(em -> {
            em.persist(DoHeader.builder().id(201L).companyId(137L).code("DO-001").name("DO test")
                    .transDate(date).period("2026-10").currency("VND").exchangeRate(BigDecimal.ONE)
                    .createDate(date).status(1).build());
            em.persist(DoTransaction.builder().id(200L).companyId(137L).headerId(201L).headerCode("DO-001")
                    .code("DO-001-1").itemId(10L).siteId(20L).warehouseId(30L).unit("BOX")
                    .quantity(BigDecimal.TEN).status(1).build());
            return null;
        });
    }

    private MdItemCatalog items() {
        MdItemCatalog items = mock(MdItemCatalog.class);
        when(items.activeItemsWithDetailsByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(10L,
                ItemDTO.builder().id(10L).code("HH-001").name("Thép tấm").unit("PCS")
                        .exchanges(List.of(ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS")
                                .rate(BigDecimal.TEN).status(1).build())).build()));
        return items;
    }

    private RefUsageSoDTO request(String gi, String quantity) {
        return RefUsageSoDTO.builder().sourceType("DO").sourceCode("DO-001").sourceTransId(200L)
                .targetType("INV-GI").targetCode(gi).targetTransId(1L).targetItemCode("HH-001")
                .quantity(new BigDecimal(quantity)).unit("PCS").build();
    }
}
