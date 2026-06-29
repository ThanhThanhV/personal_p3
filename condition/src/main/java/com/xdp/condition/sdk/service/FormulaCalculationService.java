package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.FormulaEvalResult;
import com.xdp.condition.sdk.dto.FormulaItemResult;
import com.xdp.condition.sdk.dto.RunFormulaTestRequest;
import com.xdp.condition.sdk.dto.RunFormulaTestResponse.FormulaError;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.model.PricePolicyRule;
import com.xdp.condition.sdk.model.PricingFormulaVariable;
import com.xdp.condition.sdk.model.PricingFormulaVersion;
import com.xdp.condition.sdk.repository.FormulaVariableRepo;
import com.xdp.condition.sdk.repository.FormulaVersionRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.FormulaJoinUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Tính giá cho rule {@code method == FORMULA}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FormulaCalculationService {

    private static final String REF_TYPE_PRICE_POLICY = "PRICE_POLICY";
    private static final String ITEM_LOOKUP_SOURCE = "scm_so_item_get_by_context";

    private final FormulaVersionRepo     formulaVersionRepo;
    private final FormulaVariableRepo    formulaVariableRepo;
    private final ConditionPayloadBuilder conditionPayloadBuilder;
    private final EventService            eventService;
    private final FormulaExpressionEngine expressionEngine;
    private final PriceCalculationEngine  priceCalculationEngine;
    private final ItemClient              itemClient;

    public List<FormulaItemResult> calculateAll(RequestContext ctx, PricePolicy policy, PricePolicyRule rule) {
        Long companyId = ctx.getCompanyId();
        String formulaCode = rule.getFormulaCode();
        String versionCode = rule.getFormulaVersion();
        List<String> joinField = rule.getJoinField();

        // [0] Mode dual: join-key dẫn dắt bằng itemCode (ưu tiên, kể cả khi có cả hai) hoặc itemId
        boolean byCode = joinField != null && joinField.contains("itemCode");
        boolean byId   = joinField != null && joinField.contains("itemId");
        if (!byCode && !byId) {
            return List.of(FormulaItemResult.error(null, null, "JOIN_FIELD_INVALID",
                    "joinField phải chứa 'itemId' hoặc 'itemCode'"));
        }

        // [1] Pin version theo rule.formulaVersion
        PricingFormulaVersion version = formulaVersionRepo
                .findByCompanyIdAndFormulaCodeAndVersionCode(companyId, formulaCode, versionCode)
                .orElse(null);
        if (version == null) {
            return List.of(FormulaItemResult.error(null, null, "FORMULA_VERSION_NOT_FOUND",
                    "Không tìm thấy version '" + versionCode + "' của công thức '" + formulaCode + "'"));
        }
        String expression = version.getExpression();

        // [2] Biến dùng trong expression + spec cho engine
        List<String> usedCodes = expressionEngine.detectVariableCodes(expression);
        Map<String, PricingFormulaVariable> varByCode = loadVariables(companyId, formulaCode);
        List<RunFormulaTestRequest.VariableSpec> specs = buildSpecs(usedCodes, varByCode);

        // [3] Preflight: kiểm tra cú pháp + biến + hàm 1 lần (lỗi cấu hình → 1 kết quả lỗi chung)
        FormulaEvalResult preflight = expressionEngine.evaluate(expression, specs, null);
        if (!preflight.isValid()) {
            FormulaError err = firstError(preflight);
            return List.of(FormulaItemResult.error(null, null, err.getCode(), err.getMessage()));
        }

        // [4] Biến DATA_SOURCE thực sự dùng
        List<PricingFormulaVariable> dataSourceVars = usedCodes.stream()
                .map(varByCode::get)
                .filter(Objects::nonNull)
                .filter(v -> ConditionConstants.VariableType.DATA_SOURCE.name().equals(v.getVariableType()))
                .toList();

        if (dataSourceVars.isEmpty()) {
            // Không có nguồn nào để suy ra item universe → không có item để tính
            log.warn("---> FORMULA formulaCode={} version={} không có biến DATA_SOURCE → không có item",
                    formulaCode, versionCode);
            return List.of();
        }

        // [5] Payload từ condition của rule (build 1 lần, dùng chung cho mọi nguồn biến)
        JsonObject wrappedPayload = new JsonObject()
                .put("data", conditionPayloadBuilder.build(companyId, REF_TYPE_PRICE_POLICY, policy.getId()));

        // [6] Fetch + group + aggregate mỗi biến DATA_SOURCE 1 lần; index theo join-key
        Map<String, Map<String, BigDecimal>> aggByVar = new LinkedHashMap<>(); // variableCode -> (joinKey -> value)
        Map<String, Map<String, Object>> rowByKey = new LinkedHashMap<>();      // joinKey -> representative row
        Set<String> joinedKeys = null;                                          // inner-join các biến

        for (PricingFormulaVariable v : dataSourceVars) {
            List<Map<String, Object>> rows;
            try {
                rows = eventService.fetchPriceData(ctx, v.getSourceCode(), wrappedPayload);
            } catch (Exception e) {
                log.error("---> FORMULA fetch nguồn '{}' lỗi: {}", v.getSourceCode(), e.getMessage(), e);
                return List.of(FormulaItemResult.error(null, null, "EVENT_API_ERROR",
                        "Lỗi lấy dữ liệu nguồn '" + v.getSourceCode() + "': " + e.getMessage()));
            }

            Map<String, List<Map<String, Object>>> grouped = FormulaJoinUtils.groupByJoinKey(rows, joinField);
            Map<String, BigDecimal> aggByKey = new LinkedHashMap<>();
            for (var entry : grouped.entrySet()) {
                BigDecimal agg = FormulaJoinUtils.aggregate(entry.getValue(), v.getValueField(), v.getAggregateType());
                if (agg != null) {
                    aggByKey.put(entry.getKey(), agg);
                    rowByKey.putIfAbsent(entry.getKey(), entry.getValue().get(0));
                }
            }
            aggByVar.put(v.getVariableCode(), aggByKey);

            if (joinedKeys == null) {
                joinedKeys = new LinkedHashSet<>(aggByKey.keySet());
            } else {
                joinedKeys.retainAll(aggByKey.keySet());
            }
        }

        // [7] Tra ngược 1 batch theo mode
        Map<String, ItemDTO> itemByCode = null;   // CODE-FIRST: itemCode -> ItemDTO (lấy itemId)
        Map<Long, String> itemCodeById = null;    // ID-FIRST:   itemId   -> itemCode
        if (byCode) {
            Set<String> codes = new LinkedHashSet<>();
            for (String key : joinedKeys) {
                String code = asString(rowByKey.get(key).get("itemCode"));
                if (code != null) {
                    codes.add(code);
                }
            }
            try {
                itemByCode = itemClient.getMapByCodes(ctx, codes);
            } catch (Exception e) {
                log.error("---> FORMULA tra itemId theo itemCode lỗi: {}", e.getMessage(), e);
                return List.of(FormulaItemResult.error(null, null, "ITEM_LOOKUP_ERROR",
                        "Lỗi tra itemId: " + e.getMessage()));
            }
        } else {
            Set<Long> itemIds = new LinkedHashSet<>();
            for (String key : joinedKeys) {
                Long itemId = asLong(rowByKey.get(key).get("itemId"));
                if (itemId != null) {
                    itemIds.add(itemId);
                }
            }
            try {
                itemCodeById = resolveItemCodes(ctx, itemIds);
            } catch (Exception e) {
                log.error("---> FORMULA tra itemCode lỗi: {}", e.getMessage(), e);
                return List.of(FormulaItemResult.error(null, null, "ITEM_LOOKUP_ERROR",
                        "Lỗi tra itemCode: " + e.getMessage()));
            }
        }

        // [8] Eval per join-key đã match đủ mọi biến DATA_SOURCE
        List<FormulaItemResult> results = new ArrayList<>();
        for (String key : joinedKeys) {
            Map<String, Object> repRow = rowByKey.get(key);

            Long itemId;
            String itemCode;
            if (byCode) {
                itemCode = asString(repRow.get("itemCode"));
                ItemDTO dto = itemCode != null ? itemByCode.get(itemCode) : null;
                if (dto == null) {
                    results.add(FormulaItemResult.error(null, itemCode, "ITEM_NOT_FOUND",
                            "Không tìm thấy item theo itemCode '" + itemCode + "'"));
                    continue;
                }
                itemId = dto.getId();
            } else {
                itemId = asLong(repRow.get("itemId"));
                itemCode = itemCodeById.get(itemId);
            }

            // Dimension cho resolve hiệu lực — chỉ lấy khi key nằm trong joinField (giá trị mới xác định theo join-key)
            Long itemGroupId = joinField.contains("itemGroupId") ? asLong(repRow.get("itemGroupId")) : null;
            Long categoryId  = joinField.contains("categoryId")  ? asLong(repRow.get("categoryId"))  : null;
            Long brandId     = joinField.contains("brandId")     ? asLong(repRow.get("brandId"))     : null;

            Map<String, BigDecimal> inputValues = new LinkedHashMap<>();
            for (PricingFormulaVariable v : dataSourceVars) {
                inputValues.put(v.getVariableCode(), aggByVar.get(v.getVariableCode()).get(key));
            }

            FormulaEvalResult eval = expressionEngine.evaluate(expression, specs, inputValues);
            if (!eval.isValid()) {
                FormulaError err = firstError(eval);
                results.add(FormulaItemResult.error(itemId, itemCode, err.getCode(), err.getMessage()));
                continue;
            }

            BigDecimal price = priceCalculationEngine.applyRounding(eval.getResult(), rule);
            price = priceCalculationEngine.clamp(price, rule);

            Map<String, Object> resolvedVars = new LinkedHashMap<>();
            if (eval.getResolvedValues() != null) {
                resolvedVars.putAll(eval.getResolvedValues());
            }
            results.add(FormulaItemResult.success(itemId, itemCode, itemGroupId, categoryId, brandId,
                    price, eval.getExpressionNormalized(), resolvedVars));
        }
        return results;
    }

    /**
     * Tra itemCode theo itemId qua event-builder ({@link #ITEM_LOOKUP_SOURCE}).
     * Một batch call cho tất cả itemId. itemId không tìm thấy → không có trong map (itemCode null).
     */
    private Map<Long, String> resolveItemCodes(RequestContext ctx, Set<Long> itemIds) throws Exception {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        JsonArray ids = new JsonArray();
        itemIds.forEach(id -> ids.add(String.valueOf(id)));
        JsonObject payload = new JsonObject().put("data", new JsonObject().put("itemIds", ids));

        Map<Long, String> byId = new HashMap<>();
        for (Map<String, Object> row : eventService.fetchPriceData(ctx, ITEM_LOOKUP_SOURCE, payload)) {
            Long id = asLong(row.get("itemId"));
            if (id != null) {
                byId.put(id, asString(row.get("itemCode")));
            }
        }
        return byId;
    }

    private Map<String, PricingFormulaVariable> loadVariables(Long companyId, String formulaCode) {
        Map<String, PricingFormulaVariable> byCode = new LinkedHashMap<>();
        for (PricingFormulaVariable v : formulaVariableRepo
                .findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(companyId, formulaCode)) {
            byCode.putIfAbsent(v.getVariableCode(), v);
        }
        return byCode;
    }

    private List<RunFormulaTestRequest.VariableSpec> buildSpecs(
            List<String> usedCodes, Map<String, PricingFormulaVariable> varByCode) {
        List<RunFormulaTestRequest.VariableSpec> specs = new ArrayList<>();
        for (String code : usedCodes) {
            PricingFormulaVariable v = varByCode.get(code);
            if (v == null) {
                continue;
            }
            RunFormulaTestRequest.VariableSpec spec = new RunFormulaTestRequest.VariableSpec();
            spec.setVariableCode(code);
            spec.setVariableType(v.getVariableType());
            spec.setConstantValue(v.getConstantValue());
            specs.add(spec);
        }
        return specs;
    }

    private static FormulaError firstError(FormulaEvalResult result) {
        if (result.getErrors() != null && !result.getErrors().isEmpty()) {
            return result.getErrors().get(0);
        }
        return new FormulaError("FORMULA_EVAL_ERROR", "Lỗi tính công thức không xác định", null);
    }

    private static Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String asString(Object value) {
        return value != null ? String.valueOf(value) : null;
    }
}
