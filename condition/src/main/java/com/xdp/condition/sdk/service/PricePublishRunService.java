package com.xdp.condition.sdk.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.model.*;
import com.xdp.condition.sdk.repository.*;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.SnowflakeId;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PricePublishRunService {

    private static final String FIX_PRICE          = "FIX_PRICE";
    private static final String SOURCE_PRICE        = "SOURCE_PRICE";
    private static final String SOURCE_PLUS_PERCENT = "SOURCE_PLUS_PERCENT";
    private static final String SOURCE_PLUS_AMOUNT  = "SOURCE_PLUS_AMOUNT";

    private static final String MODE_EXPIRE_AND_INSERT = "EXPIRE_AND_INSERT";
    private static final String MODE_SKIP_EXISTING     = "SKIP_EXISTING";
    private static final String MODE_OVERRIDE_EXISTING = "OVERRIDE_EXISTING";
    private static final String MODE_ERROR_IF_EXISTS   = "ERROR_IF_EXISTS";

    private final PricePolicyRepo         policyRepo;
    private final PricePolicyRuleRepo     ruleRepo;
    private final PriceDataSourceRepo     dataSourceRepo;
    private final ItemPriceRepo           itemPriceRepo;
    private final ItemPriceHistoryRepo    historyRepo;
    private final PricePublishRunRepo     runRepo;
    private final PricePublishRunLineRepo runLineRepo;
    private final ConditionPayloadBuilder    conditionPayloadBuilder;
    private final EventService               eventService;
    private final PricePolicyActionLogService actionLogService;

    private final ObjectMapper objectMapper;

    @Transactional
    public PricePublishRun publish(RequestContext ctx, Long policyId) throws Exception {
        // Load policy trước để biết state (PENDING_APPROVE vs APPROVED → actionType)
        PricePolicy policy = policyRepo.findByCompanyIdAndId(ctx.getCompanyId(), policyId)
                .filter(p -> Integer.valueOf(1).equals(p.getStatus()))
                .orElseThrow(() -> new EntityNotFoundException(PricePolicy.class, policyId));

        String actionType = "PENDING_APPROVE".equals(policy.getState())
                ? "APPROVE_PUBLISH" : "RE_PUBLISH";

        return actionLogService.logAction(
                ctx, policyId, policy.getCode(),
                actionType, "PricePublishRunService.publish",
                () -> {
                    try {
                        return doPublish(ctx, policy);
                    } catch (Exception e) {
                        if (e instanceof RuntimeException re) throw re;
                        throw new RuntimeException(e);
                    }
                },
                true
        ).result();
    }

    private PricePublishRun doPublish(RequestContext ctx, PricePolicy policy) throws Exception {
        Long policyId = policy.getId();
        Long companyId = ctx.getCompanyId();
        String requester = ctx.getRequester();
        Instant now = Instant.now();

        // validate: chỉ PENDING_APPROVE hoặc APPROVED mới được publish
        if (!"PENDING_APPROVE".equals(policy.getState()) && !"APPROVED".equals(policy.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }

        // [2] Load rule, block FORMULA
        PricePolicyRule rule = ruleRepo
                .findByCompanyIdAndPolicyIdAndStatus(companyId, policyId, ConditionConstants.ACTIVE)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicyRule.class, policyId));

        if ("FORMULA".equals(rule.getMethod())) {
            throw new BusinessException("FORMULA method is not supported in publish");
        }

        // [3] Load data source
        PriceDataSource dataSource = dataSourceRepo
                .findByCompanyIdAndId(companyId, policy.getDataSourceId())
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, policy.getDataSourceId()));

        // [4] Build payload
        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policyId);
        JsonObject wrappedPayload = new JsonObject().put("data", flatPayload);

        String runCode = "APPROVE-" + policy.getCode() + "-" + System.currentTimeMillis();
        String publishMode = policy.getPublishMode() != null ? policy.getPublishMode() : MODE_EXPIRE_AND_INSERT;
        String currency = policy.getCurrency() != null ? policy.getCurrency() : "VND";
        String priceType = (policy.getFromDate() != null || policy.getToDate() != null) ? "period" : "fix";

        // [5] Fetch rows from event-builder
        List<Map<String, Object>> rows;
        try {
            rows = eventService.fetchPriceData(ctx, dataSource.getSourceCode(), wrappedPayload);
        } catch (Exception ex) {
            // Fail-fast: ghi run FAILED, không thay đổi policy state
            PricePublishRun failedRun = PricePublishRun.of(companyId, policyId, policy.getCode(),
                    runCode, publishMode, flatPayload.encode(), requester, now);
            failedRun.setTotalCount(0);
            failedRun.setSuccessCount(0);
            failedRun.setErrorCount(0);
            failedRun.setRunStatus("FAILED");
            log.error("---> PricePublishRunService.publish() EVENT_API_ERROR policyId={}: {}", policyId, ex.getMessage(), ex);
            return runRepo.save(failedRun);
        }

        // [6] Create run header
        PricePublishRun run = PricePublishRun.of(companyId, policyId, policy.getCode(),
                runCode, publishMode, flatPayload.encode(), requester, now);
        run.setTotalCount(rows.size());
        runRepo.save(run);

        // [7] Per-row: calculate + apply publishMode
        List<PricePublishRunLine> lines = new ArrayList<>();
        int successCount = 0, errorCount = 0;

        for (Map<String, Object> row : rows) {
            Object itemIdRaw   = row.get("itemId");
            Object itemCodeRaw = row.get("itemCode") != null ? row.get("itemCode") : row.get("code");

            Long   itemId   = itemIdRaw   != null ? Long.parseLong(itemIdRaw.toString())   : null;
            String itemCode = itemCodeRaw != null ? itemCodeRaw.toString()                  : null;

            if (itemId == null || itemCode == null) {
                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), null, null, null, "ERROR",
                        "JOIN_NOT_MATCH", "itemId or itemCode is null in event-builder response",
                        requester, now));
                errorCount++;
                continue;
            }

            // Calculate price
            BigDecimal resultPrice;
            String     trace;
            Map<String, Object> resolvedVariables;

            try {
                Object[] calc = calculatePrice(row, rule);
                resultPrice        = (BigDecimal) calc[0];
                trace              = (String) calc[1];
                //noinspection unchecked
                resolvedVariables  = (Map<String, Object>) calc[2];
            } catch (Exception ex) {
                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), null, null, null, "ERROR",
                        "FIELD_NOT_FOUND", ex.getMessage(), requester, now));
                errorCount++;
                continue;
            }

            String inputJsonStr = toJson(resolvedVariables);

            // Query existing price for THIS policy only
            Optional<ItemPrice> existingOpt = itemPriceRepo
                    .findFirstByCompanyIdAndItemIdAndSourcePolicyIdAndStatus(companyId, itemId, policyId, 1);

            try {
                String lineStatus = applyPublishMode(
                        companyId, policyId, policy, itemId, itemCode, currency, priceType,
                        resultPrice, runCode, publishMode, existingOpt, requester, now);

                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), inputJsonStr, trace, resultPrice, lineStatus,
                        "SKIPPED".equals(lineStatus) ? "PRICE_EXISTS" : null, null,
                        requester, now));

                if ("SUCCESS".equals(lineStatus)) {
                    successCount++;
                } else {
                    errorCount++;
                }
            } catch (Exception ex) {
                log.error("---> publish item={} error: {}", itemCode, ex.getMessage(), ex);
                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), inputJsonStr, trace, resultPrice, "ERROR",
                        null, ex.getMessage(), requester, now));
                errorCount++;
            }
        }

        runLineRepo.saveAll(lines);

        // [8] Update run header
        String runStatus;
        if (errorCount == 0) {
            runStatus = "SUCCESS";
        } else if (successCount > 0) {
            runStatus = "PARTIAL_ERROR";
        } else {
            runStatus = "FAILED";
        }

        run.setSuccessCount(successCount);
        run.setErrorCount(errorCount);
        run.setRunStatus(runStatus);
        run.setModifiedDate(now);
        run.setUpdateBy(requester);
        runRepo.save(run);

        // [9] Update policy state = APPROVED (nếu run không phải FAILED)
        if (!"FAILED".equals(runStatus)) {
            policy.setState("APPROVED");
            policy.setModifiedDate(now);
            policy.setUpdateBy(requester);
            policyRepo.save(policy);
        }

        return run;
    }

    // ─────────────────────────────────────────────────────
    // publishMode logic
    // ─────────────────────────────────────────────────────

    private String applyPublishMode(Long companyId, Long policyId, PricePolicy policy,
                                    Long itemId, String itemCode, String currency, String priceType,
                                    BigDecimal result, String runCode, String publishMode,
                                    Optional<ItemPrice> existingOpt, String requester, Instant now) {
        boolean exists = existingOpt.isPresent();

        switch (publishMode) {
            case MODE_SKIP_EXISTING -> {
                if (exists) return "SKIPPED";
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return "SUCCESS";
            }
            case MODE_ERROR_IF_EXISTS -> {
                if (exists) return "ERROR";
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return "SUCCESS";
            }
            case MODE_OVERRIDE_EXISTING -> {
                if (exists) {
                    ItemPrice existing = existingOpt.get();
                    BigDecimal oldPrice = existing.getPrice();
                    existing.setPrice(result);
                    existing.setPublishRunCode(runCode);
                    existing.setModifiedDate(now);
                    existing.setUpdateBy(requester);
                    ItemPrice saved = itemPriceRepo.save(existing);
                    historyRepo.save(ItemPriceHistory.of(companyId, saved.getId(), runCode,
                            "UPDATE", oldPrice, result, requester, now));
                    return "SUCCESS";
                }
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return "SUCCESS";
            }
            default -> { // EXPIRE_AND_INSERT
                BigDecimal oldPrice = null;
                if (exists) {
                    ItemPrice existing = existingOpt.get();
                    oldPrice = existing.getPrice();
                    existing.setStatus(0);
                    existing.setModifiedDate(now);
                    existing.setUpdateBy(requester);
                    itemPriceRepo.save(existing);
                }
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now,
                        exists ? "EXPIRE_AND_INSERT" : "INSERT", oldPrice);
                return "SUCCESS";
            }
        }
    }

    private void insertItemPrice(Long companyId, Long policyId, PricePolicy policy,
                                  Long itemId, String itemCode, String currency, String priceType,
                                  BigDecimal price, String runCode,
                                  String requester, Instant now,
                                  String historyActionType, BigDecimal oldPrice) {
        ItemPrice ip = ItemPrice.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .itemId(itemId)
                .itemCode(itemCode)
                .currency(currency)
                .price(price)
                .type(priceType)
                .fromDate(policy.getFromDate() != null ? policy.getFromDate() : now)
                .toDate(policy.getToDate())
                .sourcePolicyId(policyId)
                .sourcePolicyCode(policy.getCode())
                .publishRunCode(runCode)
                .createDate(now)
                .modifiedDate(now)
                .createBy(requester)
                .updateBy(requester)
                .status(1)
                .build();
        ItemPrice saved = itemPriceRepo.save(ip);
        historyRepo.save(ItemPriceHistory.of(companyId, saved.getId(), runCode,
                historyActionType, oldPrice, price, requester, now));
    }

    // ─────────────────────────────────────────────────────
    // Price calculation
    // ─────────────────────────────────────────────────────

    /** Returns [BigDecimal resultPrice, String trace, Map<String,Object> resolvedVariables] */
    private Object[] calculatePrice(Map<String, Object> row, PricePolicyRule rule) {
        String method = rule.getMethod();

        return switch (method) {
            case FIX_PRICE -> {
                BigDecimal result = applyRounding(rule.getFixedPrice(), rule);
                result = clamp(result, rule);
                yield new Object[]{result, "fixedPrice=" + rule.getFixedPrice(),
                        Map.of("fixedPrice", rule.getFixedPrice())};
            }
            case SOURCE_PRICE -> {
                BigDecimal base = requireBase(row, rule);
                BigDecimal result = applyRounding(base, rule);
                result = clamp(result, rule);
                yield new Object[]{result, rule.getBaseField() + "=" + base,
                        Map.of(rule.getBaseField(), base)};
            }
            case SOURCE_PLUS_PERCENT -> {
                BigDecimal base = requireBase(row, rule);
                BigDecimal pct = rule.getMarkupPercent() != null ? rule.getMarkupPercent() : BigDecimal.ZERO;
                BigDecimal result = applyRounding(
                        base.multiply(BigDecimal.ONE.add(pct.divide(BigDecimal.valueOf(100)))), rule);
                result = clamp(result, rule);
                yield new Object[]{result, base + " * (1 + " + pct + "/100)",
                        Map.of(rule.getBaseField(), base, "markupPercent", pct)};
            }
            case SOURCE_PLUS_AMOUNT -> {
                BigDecimal base = requireBase(row, rule);
                BigDecimal amt = rule.getMarkupAmount() != null ? rule.getMarkupAmount() : BigDecimal.ZERO;
                BigDecimal result = applyRounding(base.add(amt), rule);
                result = clamp(result, rule);
                yield new Object[]{result, base + " + " + amt,
                        Map.of(rule.getBaseField(), base, "markupAmount", amt)};
            }
            default -> throw new IllegalArgumentException("Method '" + method + "' not supported in publish");
        };
    }

    private BigDecimal requireBase(Map<String, Object> row, PricePolicyRule rule) {
        Object raw = row.get(rule.getBaseField());
        if (raw == null) throw new IllegalArgumentException(
                "baseField '" + rule.getBaseField() + "' not found in event-builder response");
        return new BigDecimal(raw.toString());
    }

    private BigDecimal applyRounding(BigDecimal value, PricePolicyRule rule) {
        if (value == null) return null;
        String type = rule.getRoundingType();
        BigDecimal step = rule.getRoundingStep();
        if (type == null || "NONE".equals(type) || step == null || step.compareTo(BigDecimal.ZERO) <= 0)
            return value;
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

    private String toJson(Map<String, Object> map) {
        if (map == null) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return map.toString();
        }
    }
}
