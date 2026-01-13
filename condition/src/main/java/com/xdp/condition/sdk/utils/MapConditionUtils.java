package com.xdp.condition.sdk.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.MapUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;

public class MapConditionUtils extends MapUtils {



    public static Double safe(Double d) {
        return d == null ? 0D : d;
    }

    public static List<Map<String, Object>> getListMap(Map<String, Object> map, String key) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (map != null) {
            if (map.containsKey(key)) {
                Object value = map.get(key);
                if (value instanceof List) {
                    return (List<Map<String, Object>>) value;
                }
            }
        }
        return result;
    }

    public static String replace(Map<String, Object> mapper, String temp) {
        StringBuilder buffer = new StringBuilder();
        if (temp != null && !temp.isEmpty()) {
            Matcher matcher = Constants.PATTERN_URI.matcher(temp);
            int count = 0;
            while (matcher.find()) {
                String name = matcher.group("name");
                if (mapper != null && mapper.containsKey(name)) {
                    Object value = mapper.get(name);
                    if (value == null) {
                        value = "";
                    }
                    matcher.appendReplacement(buffer, value.toString());
                } else {
                    matcher.appendReplacement(buffer, "N/A");
                }
                count++;
                if (count > 1000) {
                    break;
                }
            }
            matcher.appendTail(buffer);
        }
        return buffer.toString();
    }

    public static Map<String, Object> convertStringToMap(String str) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.readValue(str, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new HashMap<>();
    }

    public static Map<String, Object> toMap(Object obj) {
        return new ObjectMapper().convertValue(obj, new TypeReference<Map<String, Object>>() {
        });
    }

    public static BigDecimal getBigDecimal(Map<?, ?> obj, String key) {
        if (obj == null || key == null) {
            return null;
        }
        Object value = obj.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return new BigDecimal(value.toString());
        }
        if (value instanceof String) {
            String str = ((String) value).trim();
            if (str.isEmpty()) {
                return null;
            }
            try {
                return new BigDecimal(str);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static final ObjectMapper mapper = new ObjectMapper();

    public static String toJsonValue(Object value) {
        try {
            if (value == null) {
                return null;
            }
            if (value instanceof List<?> list) {
                return mapper.writeValueAsString(list);
            } else {
                // Single value -> bọc trong list
                Object wrapped = Collections.singletonList(value);
                return mapper.writeValueAsString(wrapped);
            }
        } catch (Exception e) {
            throw new RuntimeException("Lỗi convert sang JSON: " + e.getMessage(), e);
        }
    }

    public static List<Object> parseJsonValue(String jsonStr) {
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return mapper.readValue(jsonStr, new TypeReference<>() {});
        } catch (Exception e) {
            throw new RuntimeException("Lỗi parse JSON: " + jsonStr, e);
        }
    }

    public static Object parseJsonSingle(String jsonStr) {
        List<Object> list = parseJsonValue(jsonStr);
        return list.isEmpty() ? null : list.getFirst();
    }
}
