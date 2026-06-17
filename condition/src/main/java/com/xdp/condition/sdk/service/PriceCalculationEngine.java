package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.model.PricePolicyRule;
import com.xdp.condition.sdk.utils.ConditionConstants;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Shared price calculation engine — tính giá từ một row dữ liệu + rule.
 * Dùng chung bởi PricePolicyPreviewService (dry-run) và PricePublishRunService (ghi DB).
 */
@Service
public class PriceCalculationEngine {

    public record CalculationResult(
            BigDecimal price,
            String trace,
            Map<String, Object> resolvedVariables,
            String errorCode,
            String errorMessage
    ) {
        public boolean isSuccess() {
            return errorCode == null;
        }

        public static CalculationResult error(String code, String msg) {
            return new CalculationResult(null, null, null, code, msg);
        }

        public static CalculationResult success(BigDecimal price, String trace, Map<String, Object> vars) {
            return new CalculationResult(price, trace, vars, null, null);
        }
    }

    /**
     * Tính giá cho 1 row từ event-builder theo rule.
     * Kết quả đã được applyRounding + clamp.
     */
    public CalculationResult calculate(Map<String, Object> row, PricePolicyRule rule) {
        String method = rule.getMethod();

        if (ConditionConstants.FIX_PRICE.equals(method)) {
            BigDecimal result = applyRounding(rule.getFixedPrice(), rule);
            result = clamp(result, rule);
            return CalculationResult.success(result,
                    "fixedPrice=" + rule.getFixedPrice(),
                    Map.of("fixedPrice", rule.getFixedPrice()));
        }

        Object baseRaw = row.get(rule.getBaseField());
        if (baseRaw == null) {
            return CalculationResult.error("FIELD_NOT_FOUND",
                    "baseField '" + rule.getBaseField() + "' not found in row");
        }

        BigDecimal base = new BigDecimal(baseRaw.toString());
        BigDecimal result;
        String trace;
        Map<String, Object> vars;

        switch (method) {
            case ConditionConstants.SOURCE_PRICE -> {
                result = base;
                trace = rule.getBaseField() + "=" + base;
                vars = Map.of(rule.getBaseField(), base);
            }
            case ConditionConstants.SOURCE_PLUS_PERCENT -> {
                BigDecimal pct = rule.getMarkupPercent() != null ? rule.getMarkupPercent() : BigDecimal.ZERO;
                result = base.multiply(BigDecimal.ONE.add(pct.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)));
                trace = base + " * (1 + " + pct + "/100)";
                vars = Map.of(rule.getBaseField(), base, "markupPercent", pct);
            }
            case ConditionConstants.SOURCE_PLUS_AMOUNT -> {
                BigDecimal amt = rule.getMarkupAmount() != null ? rule.getMarkupAmount() : BigDecimal.ZERO;
                result = base.add(amt);
                trace = base + " + " + amt;
                vars = Map.of(rule.getBaseField(), base, "markupAmount", amt);
            }
            default -> {
                return CalculationResult.error("METHOD_INVALID",
                        "Method '" + method + "' not supported");
            }
        }

        result = applyRounding(result, rule);
        result = clamp(result, rule);
        return CalculationResult.success(result, trace, vars);
    }

    public BigDecimal applyRounding(BigDecimal value, PricePolicyRule rule) {
        if (value == null) return null;
        String type = rule.getRoundingType();
        BigDecimal step = rule.getRoundingStep();
        if (type == null || "NONE".equals(type) || step == null || step.compareTo(BigDecimal.ZERO) <= 0) {
            return value;
        }
        return switch (type) {
            case "FLOOR" -> value.divide(step, 0, RoundingMode.FLOOR).multiply(step);
            case "CEIL"  -> value.divide(step, 0, RoundingMode.CEILING).multiply(step);
            case "ROUND" -> value.divide(step, 0, RoundingMode.HALF_UP).multiply(step);
            default      -> value;
        };
    }

    public BigDecimal clamp(BigDecimal value, PricePolicyRule rule) {
        if (value == null) return null;
        if (rule.getMinPrice() != null && value.compareTo(rule.getMinPrice()) < 0) return rule.getMinPrice();
        if (rule.getMaxPrice() != null && value.compareTo(rule.getMaxPrice()) > 0) return rule.getMaxPrice();
        return value;
    }
}
