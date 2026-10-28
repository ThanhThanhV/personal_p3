package com.xdp.so.migrate;

import com.xdp.so.migrate.dto.RefUsageMigrationIssue;
import com.xdp.so.migrate.repository.MigrationDocument;
import com.xdp.so.migrate.repository.MigrationItem;
import com.xdp.so.migrate.repository.RefUsageMigrationRepository.QuantityStorage;
import com.xdp.so.migrate.service.MigrationMessages;
import com.xdp.so.migrate.service.RefUsageMigrationPlanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefUsageMigrationPlannerTest {
    private final RefUsageMigrationPlanner planner = new RefUsageMigrationPlanner(new MigrationMessages());
    private final List<QuantityStorage> storage = List.of(new QuantityStorage("quantity", 38, 12),
            new QuantityStorage("base_quantity", 38, 12));

    @Test
    void rebuildsBothEdgesInSourceUnitsWithForwardMultiStepConversion() {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument delivery = document("DO", 10L, "2", "BOX", order);
        MigrationDocument issue = document("INV-GI", 100L, "5", "PCS", delivery);
        RefUsageMigrationPlanner.Plan result = plan(List.of(order), List.of(delivery), List.of(issue), items("10"));
        assertEquals(0, result.errorCount());
        assertEquals(2, result.rows().size());
        assertQuantity("20", result.rows().getFirst().quantity());
        assertEquals("PCS", result.rows().getFirst().unit());
        assertQuantity("0.5", result.rows().getLast().quantity());
        assertEquals("BOX", result.rows().getLast().unit());
        assertQuantity("5", result.rows().getLast().baseQuantity());
    }

    @Test
    void pendingAndApprovedDeliveriesAreSummedBeforeCheckingTheOrderLimit() {
        MigrationDocument order = document("SO", 1L, "15", "PCS", null);
        MigrationDocument first = document("DO", 10L, "1", "BOX", order);
        MigrationDocument second = status(document("DO", 11L, "1", "BOX", order), 2, 1);
        RefUsageMigrationPlanner.Plan result = plan(List.of(order), List.of(first, second), List.of(), items("10"));
        assertEquals(1, result.errors().size());
        RefUsageMigrationIssue error = result.errors().getFirst();
        assertEquals("SOURCE_EXCEEDED", error.code());
        assertQuantity("15", error.sourceQuantity());
        assertQuantity("20", error.usedQuantity());
        assertTrue(error.message().contains("SO-1") && error.message().contains("HH-001")
                && error.message().contains("Thép tấm"));
    }

    @Test
    void multipleIssuesCannotExceedTheSameDelivery() {
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", null);
        RefUsageMigrationPlanner.Plan result = plan(List.of(), List.of(delivery), List.of(
                document("INV-GI", 100L, "6", "PCS", delivery),
                document("INV-GI", 101L, "6", "PCS", delivery)), items("10"));
        assertEquals(List.of("SOURCE_EXCEEDED"), codes(result));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3, 4, 5, 6, 7})
    void cancelledRejectedDraftAndInactiveDeliveriesDoNotConsumeAnOrder(int status) {
        MigrationDocument order = document("SO", 1L, "1", "PCS", null);
        MigrationDocument delivery = status(document("DO", 10L, "100", "BOX", order), status, 1);
        assertTrue(plan(List.of(order), List.of(delivery), List.of(), items("10")).rows().isEmpty());
    }

    @Test
    void standaloneDeliveryDoesNotInventAnOrderReference() {
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", null);
        RefUsageMigrationPlanner.Plan result = plan(List.of(), List.of(delivery), List.of(
                document("INV-GI", 100L, "5", "PCS", delivery)), items("10"));
        assertEquals(0, result.errorCount());
        assertEquals(1, result.rows().size());
        assertEquals("DO", result.rows().getFirst().sourceType());
    }

    @Test
    void inactiveOrUnapprovedSourceIsDetailedInsteadOfSilentlyDiscarded() {
        MigrationDocument order = status(document("SO", 1L, "100", "PCS", null), 4, 1);
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", order);
        RefUsageMigrationPlanner.Plan result = plan(List.of(order), List.of(delivery), List.of(), items("10"));
        assertEquals(List.of("SOURCE_INVALID"), codes(result));
        assertEquals("DO-10", result.errors().getFirst().documentCode());
        assertEquals("SO-1", result.errors().getFirst().referenceCode());
    }

    @Test
    void missingItemAndReferenceCannotBeRepairedByGuessing() {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", order);
        assertEquals(List.of("SOURCE_INVALID"), codes(plan(List.of(), List.of(delivery), List.of(), items("10"))));
        assertEquals(List.of("QUANTITY_INVALID"), codes(plan(List.of(order), List.of(delivery), List.of(), Map.of())));
    }

    @Test
    void mismatchedWarehouseOrPositionCannotBeNormalizedIntoTheSource() {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument row = document("DO", 10L, "1", "BOX", order);
        MigrationDocument delivery = new MigrationDocument(row.type(), row.id(), row.code(), row.headerId(),
                row.headerCode(), row.storedHeaderCode(), row.headerStatus(), row.lineStatus(), row.refId(),
                row.refCode(), row.refHeaderCode(), row.itemCode(), row.itemName(), row.siteCode(), "OTHER-WH", 99L,
                row.posted(), row.unit(), row.quantity());
        assertEquals(List.of("DIMENSION_MISMATCH"), codes(plan(List.of(order), List.of(delivery), List.of(), items("10"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", " "})
    void missingForwardConversionIsReportedWithBothUnits(String unit) {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument delivery = document("DO", 10L, "1", unit, order);
        RefUsageMigrationPlanner.Plan result = plan(List.of(order), List.of(delivery), List.of(), items("10"));
        assertEquals(List.of("CONVERSION_INVALID"), codes(result));
        String message = result.errors().getFirst().message();
        assertTrue(message.contains("DO-10") && message.contains("HH-001") && message.contains("PCS")
                && message.contains("SO-1"));
    }

    @Test
    void nonTerminatingDivisionAndColumnPrecisionLossAreBlocked() {
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", null);
        MigrationDocument issue = document("INV-GI", 100L, "1", "PCS", delivery);
        assertEquals(List.of("CONVERSION_INVALID"), codes(plan(List.of(), List.of(delivery), List.of(issue), items("3"))));
        RefUsageMigrationPlanner.Plan precision = planner.prepare(List.of(), List.of(delivery), List.of(issue),
                items("1000"), List.of(new QuantityStorage("quantity", 38, 2),
                        new QuantityStorage("base_quantity", 38, 2)), 10);
        assertEquals(List.of("CONVERSION_PRECISION"), codes(precision));
        assertTrue(precision.rows().isEmpty());
    }

    @Test
    void ambiguousRatesAreBlockedInsteadOfChoosingTheFirstRate() {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument delivery = document("DO", 10L, "1", "BOX", order);
        MigrationItem item = new MigrationItem(1L, "HH-001", "Thép tấm", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.TEN, false),
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.ONE, false)));
        assertEquals(List.of("CONVERSION_INVALID"), codes(plan(List.of(order), List.of(delivery), List.of(), Map.of("HH-001", item))));
    }

    @Test
    void detailLimitDoesNotHideTheTotalErrorCount() {
        List<MigrationDocument> bad = List.of(document("INV-GI", 100L, "1", "PCS", null),
                document("INV-GI", 101L, "1", "PCS", null), document("INV-GI", 102L, "1", "PCS", null));
        RefUsageMigrationPlanner.Plan result = planner.prepare(List.of(), List.of(), bad, items("10"), storage, 1);
        assertEquals(3, result.errorCount());
        assertEquals(1, result.errors().size());
    }

    @Test
    void missingMasterIsDistinguishedFromAnUnapprovedSource() {
        MigrationDocument order = document("SO", 1L, "100", "PCS", null);
        MigrationDocument row = document("DO", 10L, "1", "BOX", order);
        MigrationDocument delivery = new MigrationDocument(row.type(), row.id(), row.code(), row.headerId(),
                row.headerCode(), row.storedHeaderCode(), 1, 1, row.refId(), row.refCode(), row.refHeaderCode(),
                row.itemCode(), row.itemName(), null, null, null, true, row.unit(), row.quantity());
        assertEquals(List.of("MASTER_MISSING"), codes(plan(List.of(order), List.of(delivery), List.of(), items("10"))));
    }

    private static List<String> codes(RefUsageMigrationPlanner.Plan result) {
        return result.errors().stream().map(RefUsageMigrationIssue::code).toList();
    }

    private static void assertQuantity(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private RefUsageMigrationPlanner.Plan plan(List<MigrationDocument> orders, List<MigrationDocument> deliveries,
                                              List<MigrationDocument> issues, Map<String, MigrationItem> items) {
        return planner.prepare(orders, deliveries, issues, items, storage, 200);
    }

    static Map<String, MigrationItem> items(String boxRate) {
        return Map.of("HH-001", new MigrationItem(1L, "HH-001", "Thép tấm", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PACK", new BigDecimal(boxRate), false),
                new MigrationItem.Exchange("PACK", "PCS", BigDecimal.ONE, false))));
    }

    static MigrationDocument document(String type, Long id, String quantity, String unit, MigrationDocument source) {
        String code = type + "-" + id;
        return new MigrationDocument(type, id, code + ".1", id, code, code, 1, 1,
                source == null ? null : source.id(), source == null ? null : source.code(),
                source == null ? null : source.headerCode(), "HH-001", "Thép tấm", "SITE-A", "WH-A", null, true,
                unit, new BigDecimal(quantity));
    }

    static MigrationDocument status(MigrationDocument row, int header, int line) {
        return new MigrationDocument(row.type(), row.id(), row.code(), row.headerId(), row.headerCode(),
                row.storedHeaderCode(), header, line, row.refId(), row.refCode(), row.refHeaderCode(), row.itemCode(),
                row.itemName(), row.siteCode(), row.warehouseCode(), row.locationId(), row.posted(), row.unit(), row.quantity());
    }
}
