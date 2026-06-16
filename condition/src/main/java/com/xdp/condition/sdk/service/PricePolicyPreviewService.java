package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PreviewLineResult;
import com.xdp.condition.sdk.dto.PricePolicyPreviewResponse;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.model.PricePolicyRule;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
import com.xdp.condition.sdk.repository.PricePolicyRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.EntityNotFoundException;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PricePolicyPreviewService {

    private static final String FIX_PRICE           = ConditionConstants.FIX_PRICE;
    private static final String SOURCE_PRICE         = ConditionConstants.SOURCE_PRICE;
    private static final String SOURCE_PLUS_PERCENT  = ConditionConstants.SOURCE_PLUS_PERCENT;
    private static final String SOURCE_PLUS_AMOUNT   = ConditionConstants.SOURCE_PLUS_AMOUNT;

    private final PricePolicyRepo        policyRepo;
    private final PricePolicyRuleRepo    ruleRepo;
    private final PriceDataSourceRepo    dataSourceRepo;
    private final ConditionPayloadBuilder conditionPayloadBuilder;
    private final EventService           eventService;

    public PricePolicyPreviewResponse preview(RequestContext ctx, Long policyId) throws Exception {
        Long companyId = ctx.getCompanyId();

        // [1] Load policy
        PricePolicy policy = policyRepo.findByCompanyIdAndId(companyId, policyId)
            .filter(p -> Integer.valueOf(1).equals(p.getStatus()))
            .orElseThrow(() -> new EntityNotFoundException(PricePolicy.class, policyId));

        // [2] Load rule
        PricePolicyRule rule = ruleRepo
            .findByCompanyIdAndPolicyIdAndStatus(companyId, policyId, ConditionConstants.ACTIVE)
            .orElseThrow(() -> new EntityNotFoundException(PricePolicyRule.class, policyId));

        // [3] Load data source
        PriceDataSource dataSource = dataSourceRepo
            .findByCompanyIdAndId(companyId, policy.getDataSourceId())
            .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, policy.getDataSourceId()));

        // [4] Build payload and wrap as { "data": flatPayload } — preserve all keys as-is
        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policyId);
        if (flatPayload.isEmpty()) {
            return buildResponse(policy.getCode(), new JsonObject(), List.of(
                PreviewLineResult.builder()
                    .method(rule.getMethod())
                    .lineStatus("ERROR")
                    .errorCode("CONDITION_EMPTY")
                    .errorMessage("No condition index rows found — payload would fetch all data unbounded")
                    .build()
            ));
        }
        JsonObject wrappedPayload = new JsonObject().put("data", flatPayload);

        // [5] Fetch item list from event-builder (all methods including FIX_PRICE)
        List<Map<String, Object>> rows;
        try {
            rows = eventService.fetchPriceData(ctx, dataSource.getSourceCode(), wrappedPayload);
        } catch (Exception e) {
            return buildResponse(policy.getCode(), wrappedPayload, List.of(
                PreviewLineResult.builder()
                    .method(rule.getMethod())
                    .lineStatus("ERROR")
                    .errorCode("EVENT_API_ERROR")
                    .errorMessage(e.getMessage())
                    .build()
            ));
        }

        // [6] Per-row: tính giá, dùng row.itemId làm identifier
        List<PreviewLineResult> lines = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            lines.add(calculateLine(row, rule));
        }

        return buildResponse(policy.getCode(), wrappedPayload, lines);
    }

    private PreviewLineResult calculateLine(Map<String, Object> row, PricePolicyRule rule) {
        String itemId = row.get("itemId") != null ? String.valueOf(row.get("itemId")) : null;
        String itemName = row.get("itemName") != null ? String.valueOf(row.get("itemName")) : null;
        String itemCode = row.get("itemCode") != null ? String.valueOf(row.get("itemCode")) : null;
        String method = rule.getMethod();

        if (FIX_PRICE.equals(method)) {
            BigDecimal result = applyRounding(rule.getFixedPrice(), rule);
            result = clamp(result, rule);
            return PreviewLineResult.builder()
                    .itemId(itemId)
                    .itemCode(itemCode)
                .itemName(itemName)
                .method(method)
                .resolvedVariables(Map.of("fixedPrice", rule.getFixedPrice()))
                .trace("fixedPrice=" + rule.getFixedPrice())
                .resultPrice(result)
                .lineStatus("SUCCESS")
                .build();
        }

        Object baseRaw = row.get(rule.getBaseField());
        if (baseRaw == null) {
            return PreviewLineResult.builder()
                    .itemId(itemId)
                    .itemCode(itemCode)
                .itemName(itemName)
                .method(method)
                .lineStatus("ERROR")
                .errorCode("FIELD_NOT_FOUND")
                .errorMessage("baseField '" + rule.getBaseField() + "' not found in row")
                .build();
        }

        BigDecimal base = new BigDecimal(baseRaw.toString());
        BigDecimal result;
        String trace;

        switch (method) {
            case SOURCE_PRICE -> {
                result = base;
                trace = rule.getBaseField() + "=" + base;
            }
            case SOURCE_PLUS_PERCENT -> {
                BigDecimal pct = rule.getMarkupPercent() != null ? rule.getMarkupPercent() : BigDecimal.ZERO;
                result = base.multiply(BigDecimal.ONE.add(pct.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)));
                trace = base + " * (1 + " + pct + "/100)";
            }
            case SOURCE_PLUS_AMOUNT -> {
                BigDecimal amt = rule.getMarkupAmount() != null ? rule.getMarkupAmount() : BigDecimal.ZERO;
                result = base.add(amt);
                trace = base + " + " + amt;
            }
            default -> {
                return PreviewLineResult.builder()
                        .itemId(itemId)
                        .itemCode(itemCode)
                        .itemName(itemName)
                    .method(method)
                    .lineStatus("ERROR")
                    .errorCode("FORMULA_INVALID")
                    .errorMessage("Method '" + method + "' not supported in preview")
                    .build();
            }
        }

        result = applyRounding(result, rule);
        result = clamp(result, rule);

        return PreviewLineResult.builder()
                .itemId(itemId)
                .itemCode(itemCode)
                .itemName(itemName)
            .method(method)
            .resolvedVariables(Map.of(rule.getBaseField(), base))
            .trace(trace)
            .resultPrice(result)
            .lineStatus("SUCCESS")
            .build();
    }

    private BigDecimal applyRounding(BigDecimal value, PricePolicyRule rule) {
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

    private BigDecimal clamp(BigDecimal value, PricePolicyRule rule) {
        if (value == null) return null;
        if (rule.getMinPrice() != null && value.compareTo(rule.getMinPrice()) < 0) return rule.getMinPrice();
        if (rule.getMaxPrice() != null && value.compareTo(rule.getMaxPrice()) > 0) return rule.getMaxPrice();
        return value;
    }

    private PricePolicyPreviewResponse buildResponse(String policyCode, JsonObject payload,
                                                     List<PreviewLineResult> lines) {
        long successCount = lines.stream().filter(l -> "SUCCESS".equals(l.getLineStatus())).count();
        return PricePolicyPreviewResponse.builder()
            .policyCode(policyCode)
            .totalCount(lines.size())
            .successCount((int) successCount)
            .errorCount(lines.size() - (int) successCount)
            .resolvedPayload(payload.getMap())
            .lines(lines)
            .build();
    }

}
