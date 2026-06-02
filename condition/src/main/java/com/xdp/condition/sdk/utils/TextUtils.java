package com.xdp.condition.sdk.utils;

import lombok.experimental.UtilityClass;

@UtilityClass
public class TextUtils {

    public String trim(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    public String upper(String value) {
        String result = trim(value);

        return result == null
                ? null
                : result.toUpperCase();
    }

    public String lower(String value) {
        String result = trim(value);

        return result == null
                ? null
                : result.toLowerCase();
    }

    public String normalize(String value) {
        return trim(value);
    }

    public String normalizeUpper(String value) {
        return upper(value);
    }

    public String normalizeLower(String value) {
        return lower(value);
    }

    public boolean equalsIgnoreCase(
            String a,
            String b
    ) {
        if (a == null || b == null) {
            return false;
        }

        return a.equalsIgnoreCase(b);
    }

    public String value(Object value) {
        if (value == null) {
            return null;
        }

        return string(value.toString());
    }

    public String string(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isBlank()
                ? null
                : normalized;
    }

    public String stringKey(String value) {
        return value == null ? "#" : value.trim().toUpperCase();
    }

    public String startsWithKey(String key) {
        return key.startsWith("#") ? key : "#" + key;
    }

    public String fieldKey(String fieldKey) {
        if (fieldKey == null) {
            return null;
        }

        String key = fieldKey.trim();

        if (key.startsWith("#")) {
            key = key.substring(1);
        }

        return key;
    }

}