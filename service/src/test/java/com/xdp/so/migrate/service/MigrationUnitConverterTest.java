package com.xdp.so.migrate.service;

import com.xdp.so.migrate.repository.MigrationItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MigrationUnitConverterTest {
    @Test
    void forwardGraphDoesNotInventAnInverseConversion() {
        MigrationItem item = new MigrationItem(1L, "HH-1", "Item", "BOX", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.TEN, false)));
        assertThrows(IllegalArgumentException.class, () -> new MigrationUnitConverter().rate(item, "PCS"));
    }

    @Test
    void exactConsistentCycleTerminatesAndConflictingCycleIsRejected() {
        MigrationItem valid = new MigrationItem(1L, "HH-1", "Item", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.TEN, false),
                new MigrationItem.Exchange("PCS", "BOX", new BigDecimal("0.1"), false)));
        assertEquals(0, BigDecimal.TEN.compareTo(new MigrationUnitConverter().rate(valid, "box")));
        MigrationItem invalid = new MigrationItem(1L, "HH-1", "Item", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.TEN, false),
                new MigrationItem.Exchange("PCS", "BOX", new BigDecimal("0.2"), false)));
        assertThrows(IllegalArgumentException.class, () -> new MigrationUnitConverter().rate(invalid, "BOX"));
    }

    @Test
    void wholeQuantityOnlyAndInvalidRatesCannotSilentlyPass() {
        MigrationUnitConverter converter = new MigrationUnitConverter();
        MigrationItem item = new MigrationItem(1L, "HH-1", "Item", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.TEN, true)));
        assertThrows(IllegalArgumentException.class,
                () -> converter.validateQuantity(item, "BOX", new BigDecimal("1.5")));
        MigrationItem invalid = new MigrationItem(1L, "HH-2", "Item", "PCS", List.of(
                new MigrationItem.Exchange("BOX", "PCS", BigDecimal.ZERO, false)));
        assertThrows(IllegalArgumentException.class, () -> converter.rate(invalid, "BOX"));
    }
}
