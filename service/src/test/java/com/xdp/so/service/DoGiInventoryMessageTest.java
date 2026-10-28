package com.xdp.so.service;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoGiInventoryMessageTest {
    @Test
    void inventoryUsageMessageBelongsToTheReferenceUsageClusterInEveryLocale() throws Exception {
        for (String file : List.of("message.properties", "message_vi.properties", "message_lo.properties")) {
            String source;
            try (InputStream stream = getClass().getResourceAsStream("/language/" + file)) {
                assertNotNull(stream);
                source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            int usageGroup = source.indexOf("# Ref Usage");
            int inventoryGroup = source.indexOf("# Ref Usage - DO to Inventory GI", usageGroup);
            int message = source.indexOf("ref_usage.inventory.location.not_supported=");
            int nextGroup = source.indexOf("# Delivery Terms ", inventoryGroup);
            assertTrue(usageGroup >= 0 && inventoryGroup > usageGroup);
            assertTrue(message > inventoryGroup && message < nextGroup);
        }
    }

    @Test
    void unsupportedSourceLocationIdentifiesTheItemAndEveryDocumentInAllLocales() throws Exception {
        for (String file : List.of("message.properties", "message_vi.properties", "message_lo.properties")) {
            Properties messages = new Properties();
            try (InputStream stream = getClass().getResourceAsStream("/language/" + file)) {
                assertNotNull(stream);
                messages.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            }
            String template = messages.getProperty("ref_usage.inventory.location.not_supported");
            assertNotNull(template);
            String rendered = new MessageFormat(template, Locale.ROOT)
                    .format(new Object[]{"HH-001", "Thép tấm", "DO-001", "SO-001", "GI-001", "SO"});
            for (String detail : List.of("HH-001", "Thép tấm", "DO-001", "SO-001", "GI-001")) {
                assertTrue(rendered.contains(detail), file + ": " + detail);
            }
            assertFalse(rendered.matches(".*\\{\\d+}.*"));
            if (file.equals("message_lo.properties")) {
                assertTrue(template.matches(".*[\\u0E80-\\u0EFF].*"));
            }
        }
    }
}
