package com.xdp.so.migrate;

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
    void isolatedMigrationBundleHasCompleteMatchingEnglishVietnameseAndLaoMessages() throws Exception {
        Properties english = load("");
        assertEquals(13, english.size());
        for (String suffix : List.of("_vi", "_lo")) {
            Properties localized = load(suffix);
            assertEquals(english.keySet(), localized.keySet());
            for (String key : english.stringPropertyNames()) {
                String text = localized.getProperty(key);
                assertFalse(text.isBlank());
                assertNotEquals(english.getProperty(key), text, key);
                assertEquals(indices(english.getProperty(key)), indices(text), key);
                Object[] args = new Object[10];
                Arrays.fill(args, "sample");
                assertFalse(Pattern.compile("\\{\\d+}")
                        .matcher(new MessageFormat(text, Locale.ROOT).format(args)).find());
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
        try (InputStream input = getClass().getResourceAsStream("/migrate/ref-usage" + suffix + ".properties")) {
            assertNotNull(input);
            result.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return result;
    }
}
