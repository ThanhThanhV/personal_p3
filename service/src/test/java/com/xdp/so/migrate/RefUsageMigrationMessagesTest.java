package com.xdp.so.migrate;

import com.xdp.lib.utils.MessageContext;
import com.xdp.so.migrate.constant.MigrationConstants.Message;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefUsageMigrationMessagesTest {
    @Test
    void commonBundleGroupsAllMigrationMessagesWithMatchingEnglishVietnameseAndLaoPlaceholders() throws Exception {
        Properties english = load("");
        Set<String> keys = Arrays.stream(Message.values()).map(Message::key).collect(Collectors.toSet());
        assertEquals(13, keys.size());
        for (String suffix : List.of("_vi", "_lo")) {
            Properties localized = load(suffix);
            Set<String> migrationKeys = localized.stringPropertyNames().stream()
                    .filter(key -> key.startsWith("migrate.")).collect(Collectors.toSet());
            assertEquals(keys, migrationKeys);
            Locale locale = Locale.forLanguageTag(suffix.substring(1));
            for (String key : keys) {
                String text = localized.getProperty(key);
                assertFalse(text.isBlank());
                assertNotEquals(english.getProperty(key), text, key);
                assertEquals(indices(english.getProperty(key)), indices(text), key);
                Object[] args = new Object[10];
                Arrays.fill(args, "sample");
                assertFalse(Pattern.compile("\\{\\d+}")
                        .matcher(new MessageFormat(text, Locale.ROOT).format(args)).find());
                // Dùng đúng MessageContext của application, không chỉ đọc được file properties bằng tay.
                assertNotEquals(key, MessageContext.getMessage(key, args, locale));
                if (suffix.equals("_lo")) {
                    assertTrue(Pattern.compile("[\\u0E80-\\u0EFF]").matcher(text).find(), key);
                }
            }
        }
    }

    private Set<String> indices(String text) {
        return Pattern.compile("\\{(\\d+)}").matcher(text).results().map(match -> match.group(1))
                .collect(Collectors.toSet());
    }

    private Properties load(String suffix) throws Exception {
        Properties result = new Properties();
        String resource = "/language/message" + suffix + ".properties";
        try (InputStream input = getClass().getResourceAsStream(resource)) {
            assertNotNull(input);
            String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            int common = text.indexOf("# Migration - Common");
            int refUsage = text.indexOf("# Migration - Ref Usage SO -> DO -> Inventory GI");
            assertTrue(common >= 0 && refUsage > common);
            for (Message message : Message.values()) {
                assertTrue(text.indexOf(message.key() + "=") >
                        (message == Message.KEY_INVALID ? common : refUsage), message.key());
            }
        }
        try (InputStream input = getClass().getResourceAsStream(resource)) {
            assertNotNull(input);
            result.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return result;
    }
}
