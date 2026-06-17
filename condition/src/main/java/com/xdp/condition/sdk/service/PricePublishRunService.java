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
    private final PriceCalculationEngine     engine;

    private final ObjectMapper objectMapper;

    public List<PricePublishRun> getRunsByPolicy(RequestContext ctx, Long policyId) {
        return runRepo.findByCompanyIdAndPolicyIdOrderByCreateDateDesc(ctx.getCompanyId(), policyId);
    }

    public List<PricePublishRunLine> getLinesByRunCode(RequestContext ctx, String runCode) {
        return runLineRepo.findByCompanyIdAndRunCodeOrderByIdAsc(ctx.getCompanyId(), runCode);
    }

    @Transactional
    public PricePublishRun publish(RequestContext ctx, Long policyId) throws Exception {
        // Load policy trước để biết state (PENDING_APPROVE vs APPROVED → actionType)
        PricePolicy policy = policyRepo.findByCompanyIdAndId(ctx.getCompanyId(), policyId)
                .filter(p -> Integer.valueOf(1).equals(p.getStatus()))
                .orElseThrow(() -> new EntityNotFoundException(PricePolicy.class, policyId));

        String actionType = ConditionConstants.STATE_PENDING_APPROVE.equals(policy.getState())
                ? ConditionConstants.ACTION_APPROVE_PUBLISH : ConditionConstants.ACTION_RE_PUBLISH;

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
        if (!ConditionConstants.STATE_PENDING_APPROVE.equals(policy.getState()) && !ConditionConstants.STATE_APPROVED.equals(policy.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }

        // [2] Load rule, block FORMULA
        PricePolicyRule rule = ruleRepo
                .findByCompanyIdAndPolicyIdAndStatus(companyId, policyId, ConditionConstants.ACTIVE)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicyRule.class, policyId));

        if ("FORMULA".equals(rule.getMethod())) { // FORMULA not supported by engine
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
        String publishMode = policy.getPublishMode() != null ? policy.getPublishMode() : ConditionConstants.PUBLISH_MODE_EXPIRE_AND_INSERT;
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
            failedRun.setRunStatus(ConditionConstants.RUN_STATUS_FAILED);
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
                        rule.getMethod(), null, null, null, ConditionConstants.LINE_STATUS_ERROR,
                        "JOIN_NOT_MATCH", "itemId or itemCode is null in event-builder response",
                        requester, now));
                errorCount++;
                continue;
            }

            // Calculate price
            PriceCalculationEngine.CalculationResult calc = engine.calculate(row, rule);
            if (!calc.isSuccess()) {
                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), null, null, null, ConditionConstants.LINE_STATUS_ERROR,
                        calc.errorCode(), calc.errorMessage(), requester, now));
                errorCount++;
                continue;
            }
            BigDecimal resultPrice      = calc.price();
            String     trace            = calc.trace();
            Map<String, Object> resolvedVariables = calc.resolvedVariables();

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

                if (ConditionConstants.LINE_STATUS_SUCCESS.equals(lineStatus)) {
                    successCount++;
                } else {
                    errorCount++;
                }
            } catch (Exception ex) {
                log.error("---> publish item={} error: {}", itemCode, ex.getMessage(), ex);
                lines.add(PricePublishRunLine.of(companyId, runCode, itemId, itemCode,
                        rule.getMethod(), inputJsonStr, trace, resultPrice, ConditionConstants.LINE_STATUS_ERROR,
                        null, ex.getMessage(), requester, now));
                errorCount++;
            }
        }

        runLineRepo.saveAll(lines);

        // [8] Update run header
        String runStatus;
        if (errorCount == 0) {
            runStatus = ConditionConstants.RUN_STATUS_SUCCESS;
        } else if (successCount > 0) {
            runStatus = ConditionConstants.RUN_STATUS_PARTIAL_ERROR;
        } else {
            runStatus = ConditionConstants.RUN_STATUS_FAILED;
        }

        run.setSuccessCount(successCount);
        run.setErrorCount(errorCount);
        run.setRunStatus(runStatus);
        run.setModifiedDate(now);
        run.setUpdateBy(requester);
        runRepo.save(run);

        // [9] Update policy state = APPROVED (nếu run không phải FAILED)
        if (!ConditionConstants.RUN_STATUS_FAILED.equals(runStatus)) {
            policy.setState(ConditionConstants.STATE_APPROVED);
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
            case ConditionConstants.PUBLISH_MODE_SKIP_EXISTING -> {
                if (exists) return ConditionConstants.LINE_STATUS_SKIPPED;
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
            case ConditionConstants.PUBLISH_MODE_ERROR_IF_EXISTS -> {
                if (exists) return ConditionConstants.LINE_STATUS_ERROR;
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
            case ConditionConstants.PUBLISH_MODE_OVERRIDE_EXISTING -> {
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
                    return ConditionConstants.LINE_STATUS_SUCCESS;
                }
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", null);
                return ConditionConstants.LINE_STATUS_SUCCESS;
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
                return ConditionConstants.LINE_STATUS_SUCCESS;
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

    private String toJson(Map<String, Object> map) {
        if (map == null) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return map.toString();
        }
    }
}
