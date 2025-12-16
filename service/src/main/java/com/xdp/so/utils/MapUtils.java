package com.xdp.so.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.utils.Constants;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

public class MapUtils extends com.xdp.lib.utils.MapUtils {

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

    public static BigDecimal getBigDecimal(Map<?,?> obj, String key) {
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
}
