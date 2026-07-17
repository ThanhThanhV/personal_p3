package com.xdp.scm_so.sdk.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.StaticContextAccessor;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MapUtils extends com.xdp.lib.utils.MapUtils {

    private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("(?=\\p{Upper})");

    public static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public static Map<String, Object> processMapperData(
            Map<String, Object> data
    ) {
        Map<String, Object> result = new HashMap<>();

        data.forEach((key, value) -> {
            String column = CAMEL_CASE_PATTERN
                    .splitAsStream(key)
                    .map(String::toLowerCase)
                    .collect(Collectors.joining("_"));

            result.put(column, value);
        });

        return result;
    }

    public static Map<String, Object> mergeData(Map<String, Object> existingData, Map<String, Object> newData) {
        if (ObjectUtils.isEmpty(newData)) {
            return existingData;
        }

        if (ObjectUtils.isEmpty(existingData)) {
            existingData = new HashMap<>();
        }

        for (Map.Entry<String, Object> entry : newData.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            Object oldValue = existingData.get(key);
            if (!Objects.equals(oldValue, value)) {
                existingData.put(key, value);
            }
        }

        return existingData;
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
        try {
            return mapper.readValue(str, new TypeReference<>() {
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new HashMap<>();
    }

    public static Map<String, Object> toMap(Object obj) {
        // Dùng Spring's ObjectMapper (đã có InstantValueSerializer từ ns-lib
        // JacksonConfig) để xuất Instant theo format DATE_FORMAT env — khớp
        // với MDM InstantValueDeserializer khi mapTo DTO.
        ObjectMapper springMapper = StaticContextAccessor.getBean(ObjectMapper.class);
        ObjectMapper m = springMapper != null ? springMapper : mapper;
        return m.convertValue(obj, new TypeReference<>() {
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

    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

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
            return mapper.readValue(jsonStr, new TypeReference<>() {
            });
        } catch (Exception e) {
            throw new RuntimeException("Lỗi parse JSON: " + jsonStr, e);
        }
    }

    public static Object parseJsonSingle(String jsonStr) {
        List<Object> list = parseJsonValue(jsonStr);
        return list.isEmpty() ? null : list.getFirst();
    }
}
