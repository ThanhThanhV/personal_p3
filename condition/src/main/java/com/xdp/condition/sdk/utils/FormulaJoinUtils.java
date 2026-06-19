package com.xdp.condition.sdk.utils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Helpers cho FORMULA: build join-key theo joinField, group rows theo join-key,
 * và aggregate valueField theo aggregateType.
 */
public final class FormulaJoinUtils {

    /** Non-printable separator để tránh va chạm key (vd "1"+"23" vs "12"+"3"). */
    private static final String KEY_DELIMITER = "#";

    private FormulaJoinUtils() {
    }

    /**
     * Build canonical join-key từ các phần tử joinField của row.
     * Trả về {@code null} nếu thiếu (null/blank) bất kỳ phần tử join nào → caller bỏ row đó.
     */
    public static String joinKey(Map<String, Object> row, List<String> joinField) {
        if (row == null || joinField == null || joinField.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < joinField.size(); i++) {
            Object value = row.get(joinField.get(i));
            if (value == null) {
                return null;
            }
            String s = String.valueOf(value).trim();
            if (s.isEmpty()) {
                return null;
            }
            if (i > 0) {
                sb.append(KEY_DELIMITER);
            }
            sb.append(s);
        }
        return sb.toString();
    }

    /**
     * Group rows theo join-key, giữ nguyên thứ tự xuất hiện.
     * Rows có join-key null bị bỏ.
     */
    public static Map<String, List<Map<String, Object>>> groupByJoinKey(
            List<Map<String, Object>> rows, List<String> joinField) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        if (rows == null) {
            return grouped;
        }
        for (Map<String, Object> row : rows) {
            String key = joinKey(row, joinField);
            if (key == null) {
                continue;
            }
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        return grouped;
    }

    /**
     * Aggregate {@code valueField} của một group rows theo {@code aggregateType}.
     * Trả về {@code null} nếu không có giá trị số nào dùng được (group rỗng / value thiếu / không parse được).
     */
    public static BigDecimal aggregate(List<Map<String, Object>> group, String valueField, String aggregateType) {
        if (group == null || group.isEmpty() || valueField == null) {
            return null;
        }

        ConditionConstants.AggregateType type = parseType(aggregateType);

        switch (type) {
            case FIRST:
                return toBigDecimal(group.get(0).get(valueField));
            case LATEST:
                return toBigDecimal(group.get(group.size() - 1).get(valueField));
            default:
                break;
        }

        BigDecimal acc = null;
        for (Map<String, Object> row : group) {
            BigDecimal v = toBigDecimal(row.get(valueField));
            if (v == null) {
                continue;
            }
            if (acc == null) {
                acc = v;
            } else {
                switch (type) {
                    case SUM -> acc = acc.add(v);
                    case MAX -> acc = acc.max(v);
                    case MIN -> acc = acc.min(v);
                    default -> { /* unreachable */ }
                }
            }
        }
        return acc;
    }

    private static ConditionConstants.AggregateType parseType(String aggregateType) {
        if (aggregateType == null || aggregateType.isBlank()) {
            return ConditionConstants.AggregateType.LATEST;
        }
        try {
            return ConditionConstants.AggregateType.valueOf(aggregateType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ConditionConstants.AggregateType.LATEST;
        }
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        String s = String.valueOf(value).trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
