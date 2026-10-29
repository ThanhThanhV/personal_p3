package com.xdp.so.migrate.service.refusage;

import com.xdp.so.migrate.service.refusage.MigrationItem.Exchange;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;

/**
 * Quy đổi đúng cạnh có hướng hiện hành của Kho, nhân BigDecimal chính xác, không sinh cạnh nghịch đảo/làm tròn.
 * Snapshot được cache theo Item/unit trong một lần lập plan; không gọi API hoặc truy vấn khi duyệt graph.
 * Hai đường/cycle cho hệ số khác nhau là lỗi cấu hình, không âm thầm chọn một đường để sửa ledger.
 */
final class MigrationUnitConverter {

    private final Map<String, Map<String, List<Exchange>>> graphs = new HashMap<>();
    private final Map<Key, BigDecimal> rates = new HashMap<>();

    private record Key(String itemCode, String unit) {
    }

    BigDecimal rate(MigrationItem item, String unit) {
        String normalized = normalize(unit);
        return rates.computeIfAbsent(new Key(item.code(), normalized), key -> calculate(item, normalized));
    }

    void validateQuantity(MigrationItem item, String unit, BigDecimal quantity) {
        String normalized = normalize(unit);
        Map<String, List<Exchange>> graph = graph(item);
        boolean wholeOnly = graph.getOrDefault(normalized, List.of()).stream().anyMatch(Exchange::wholeQuantityOnly);
        if (wholeOnly && quantity.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Fractional quantity in whole-only unit");
        }
    }

    /**
     * Duyệt graph có hướng theo chiều đã cấu hình, mỗi unit chỉ đưa vào hàng đợi lần đầu.
     * Gặp lại unit với hệ số khác là cấu hình mâu thuẫn; không chọn tùy ý một đường hoặc sinh cạnh nghịch đảo.
     */
    private BigDecimal calculate(MigrationItem item, String unit) {
        String base = normalize(item.unit());
        Map<String, List<Exchange>> graph = graph(item);
        Map<String, BigDecimal> values = new HashMap<>();
        Queue<String> pending = new ArrayDeque<>();
        values.put(unit, BigDecimal.ONE);
        pending.add(unit);
        while (!pending.isEmpty()) {
            String from = pending.remove();
            for (Exchange edge : graph.getOrDefault(from, List.of())) {
                BigDecimal converted = values.get(from).multiply(edge.rate());
                String to = normalize(edge.toUnit());
                BigDecimal previous = values.putIfAbsent(to, converted);
                if (previous == null) {
                    pending.add(to);
                } else if (previous.compareTo(converted) != 0) {
                    throw new IllegalArgumentException("Inconsistent conversion paths");
                }
            }
        }
        BigDecimal result = values.get(base);
        if (result == null || result.signum() <= 0) {
            throw new IllegalArgumentException("Missing forward conversion to base unit");
        }
        return result;
    }

    private Map<String, List<Exchange>> graph(MigrationItem item) {
        // Cache chỉ tồn tại trong một plan, không giữ master/quy đổi qua các lần sync khác nhau.
        return graphs.computeIfAbsent(item.code(), key -> {
            Map<String, List<Exchange>> result = new HashMap<>();
            for (Exchange exchange : item.exchanges()) {
                if (exchange.rate() == null || exchange.rate().signum() <= 0) {
                    throw new IllegalArgumentException("Invalid conversion rate");
                }
                String from = normalize(exchange.fromUnit());
                normalize(exchange.toUnit());
                result.computeIfAbsent(from, ignored -> new ArrayList<>()).add(exchange);
            }
            return result;
        });
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing unit");
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
