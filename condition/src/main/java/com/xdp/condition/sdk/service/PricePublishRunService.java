package com.xdp.condition.sdk.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.FormulaItemResult;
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

import com.xdp.condition.sdk.dto.PricePolicyItemEffectiveDTO;
import com.xdp.condition.sdk.utils.EffectiveDateHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PricePublishRunService {


    private final PricePolicyRepo policyRepo;
    private final PricePolicyRuleRepo ruleRepo;
    private final PriceDataSourceRepo dataSourceRepo;
    private final ItemPriceRepo itemPriceRepo;
    private final ItemPriceHistoryRepo historyRepo;
    private final PricePublishRunRepo runRepo;
    private final PricePublishRunLineRepo runLineRepo;
    private final ConditionPayloadBuilder conditionPayloadBuilder;
    private final EventService eventService;
    private final PricePolicyActionLogService actionLogService;
    private final PriceCalculationEngine engine;
    private final PricePolicyItemEffectiveService itemEffectiveService;
    private final FormulaCalculationService formulaCalculationService;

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

        // [2] Load rule
        PricePolicyRule rule = ruleRepo
                .findByCompanyIdAndPolicyIdAndStatus(companyId, policyId, ConditionConstants.ACTIVE)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicyRule.class, policyId));

        // Tham số run dùng chung cho mọi method
        String runCode = "APPROVE-" + policy.getCode() + "-" + System.currentTimeMillis();
        String publishMode = policy.getPublishMode() != null ? policy.getPublishMode() : ConditionConstants.PUBLISH_MODE_EXPIRE_AND_INSERT;
        String currency = policy.getCurrency() != null ? policy.getCurrency() : "VND";
        LocalDate approveDate = LocalDate.now();

        // Tính period_code của kỳ này để lưu vào policy sau publish
        LocalDate policyCustomFrom = EffectiveDateHelper.toLocalDate(policy.getFromDate());
        LocalDate policyCustomTo = EffectiveDateHelper.toLocalDate(policy.getToDate());
        String policyPeriodCode = EffectiveDateHelper.calcPeriodCode(
                policy.getEffectiveType(), policy.getPeriodType(),
                policyCustomFrom, policyCustomTo, approveDate);

        // [2b] FORMULA: item universe đến từ inner-join các nguồn biến → bỏ qua nguồn chính của policy
        if (ConditionConstants.FORMULA.equals(rule.getMethod())) {
            return doPublishFormula(ctx, policy, rule, runCode, publishMode, currency,
                    approveDate, policyPeriodCode, requester, now);
        }

        // [3] Load data source từ rule.sourceCode (nguồn dữ liệu tính giá)
        PriceDataSource dataSource = dataSourceRepo
                .findByCompanyIdAndSourceCode(companyId, rule.getSourceCode())
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, rule.getSourceCode()));

        // [4] Build payload
        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policyId);
        JsonObject wrappedPayload = new JsonObject().put("data", flatPayload);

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
            Object itemIdRaw = row.get("itemId");
            Object itemCodeRaw = row.get("itemCode") != null ? row.get("itemCode") : row.get("code");

            Long itemId = itemIdRaw != null ? Long.parseLong(itemIdRaw.toString()) : null;
            String itemCode = itemCodeRaw != null ? itemCodeRaw.toString() : null;

            if (itemId == null || itemCode == null) {
                lines.add(PricePublishRunLine.of(companyId, runCode, itemCode,
                        rule.getMethod(), null, null, null, ConditionConstants.LINE_STATUS_ERROR,
                        "JOIN_NOT_MATCH", "itemId or itemCode is null in event-builder response",
                        requester, now));
                errorCount++;
                continue;
            }

            // Calculate price
            PriceCalculationEngine.CalculationResult calc = engine.calculate(row, rule);
            if (!calc.isSuccess()) {
                lines.add(PricePublishRunLine.of(companyId, runCode, itemCode,
                        rule.getMethod(), null, null, null, ConditionConstants.LINE_STATUS_ERROR,
                        calc.errorCode(), calc.errorMessage(), requester, now));
                errorCount++;
                continue;
            }
            // itemGroup/category/brand lấy từ row để resolve effective dates trong persistCalculatedItem
            Long itemGroupId = parseLong(row.get("itemGroupId"));
            Long categoryId = parseLong(row.get("categoryId"));
            Long brandId = parseLong(row.get("brandId"));

            // Persist + apply publishMode (logic dùng chung với FORMULA)
            if (persistCalculatedItem(companyId, policyId, policy, rule, runCode, publishMode,
                    currency, itemId, itemCode, itemGroupId, categoryId, brandId,
                    calc.price(), calc.trace(), calc.resolvedVariables(),
                    approveDate, requester, now, lines)) {
                successCount++;
            } else {
                errorCount++;
            }
        }

        runLineRepo.saveAll(lines);
        return finalizeRun(run, policy, successCount, errorCount, policyPeriodCode, requester, now);
    }

    /**
     * Publish cho method FORMULA — không fetch nguồn chính của policy.
     * Item từ inner-join nguồn biến (FormulaCalculationService); mỗi item → 1 run line.
     * Một itemId có thể ra nhiều join-key → nhiều line (cho phép trùng).
     */
    private PricePublishRun doPublishFormula(RequestContext ctx, PricePolicy policy, PricePolicyRule rule,
                                             String runCode, String publishMode, String currency,
                                             LocalDate approveDate, String policyPeriodCode,
                                             String requester, Instant now) {
        Long policyId = policy.getId();
        Long companyId = ctx.getCompanyId();

        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policyId);

        List<FormulaItemResult> results = formulaCalculationService.calculateAll(ctx, policy, rule);

        PricePublishRun run = PricePublishRun.of(companyId, policyId, policy.getCode(),
                runCode, publishMode, flatPayload.encode(), requester, now);
        run.setTotalCount(results.size());
        runRepo.save(run);

        List<PricePublishRunLine> lines = new ArrayList<>();
        int successCount = 0, errorCount = 0;

        for (FormulaItemResult r : results) {
            if (!r.isSuccess()) {
                lines.add(PricePublishRunLine.of(companyId, runCode, r.itemCode(),
                        rule.getMethod(), null, null, null, ConditionConstants.LINE_STATUS_ERROR,
                        r.errorCode(), r.errorMessage(), requester, now));
                errorCount++;
                continue;
            }
            // Dimension chỉ có khi key nằm trong joinField
            // FORMULA: itemId không phải source of truth (xem FormulaCalculationService) → lookup vẫn theo itemCode
            if (persistCalculatedItem(companyId, policyId, policy, rule, runCode, publishMode,
                    currency, null, r.itemCode(), r.itemGroupId(), r.categoryId(), r.brandId(),
                    r.price(), r.trace(), r.resolvedVariables(),
                    approveDate, requester, now, lines)) {
                successCount++;
            } else {
                errorCount++;
            }
        }

        runLineRepo.saveAll(lines);
        return finalizeRun(run, policy, successCount, errorCount, policyPeriodCode, requester, now);
    }

    /**
     * Persist 1 item đã tính giá: query giá hiện hành, apply publishMode, ghi run line.
     * Trả về {@code true} nếu line là SUCCESS. Dùng chung bởi luồng simple-method và FORMULA.
     */
    private boolean persistCalculatedItem(Long companyId, Long policyId, PricePolicy policy, PricePolicyRule rule,
                                          String runCode, String publishMode, String currency,
                                          Long itemId, String itemCode, Long itemGroupId, Long categoryId, Long brandId,
                                          BigDecimal resultPrice, String trace, Map<String, Object> resolvedVariables,
                                          LocalDate approveDate, String requester, Instant now,
                                          List<PricePublishRunLine> lines) {
        String inputJsonStr = toJson(resolvedVariables);

        // Query giá đang active hiện tại theo itemId + currency (bất kỳ policy) — đồng bộ với preview
        // FORMULA không có itemId đáng tin cậy (xem FormulaCalculationService) → fallback theo itemCode
        Optional<ItemPrice> existingOpt = (itemId != null
                ? itemPriceRepo.findActivePricesByItemId(companyId, List.of(itemId), List.of(currency), Instant.now())
                : itemPriceRepo.findActivePrices(companyId, List.of(itemCode), List.of(currency), Instant.now())
        ).stream().findFirst();

        // Resolve effective dates per item (priority chain)
        PricePolicyItemEffectiveDTO effectiveDto =
                itemEffectiveService.resolveForItem(companyId, policyId, itemCode, itemGroupId, categoryId, brandId);

        String effType, effPeriodType;
        LocalDate effCustomFrom, effCustomTo;
        if (effectiveDto != null) {
            effType = effectiveDto.getEffectiveType();
            effPeriodType = effectiveDto.getPeriodType();
            effCustomFrom = effectiveDto.getCustomFrom();
            effCustomTo = effectiveDto.getCustomTo();
        } else {
            effType = policy.getEffectiveType();
            effPeriodType = policy.getPeriodType();
            // CUSTOM: fromDate/toDate của policy lưu ngày đầu/cuối kỳ
            effCustomFrom = EffectiveDateHelper.toLocalDate(policy.getFromDate());
            effCustomTo = EffectiveDateHelper.toLocalDate(policy.getToDate());
        }
        String itemPeriodCode = EffectiveDateHelper.calcPeriodCode(effType, effPeriodType, effCustomFrom, effCustomTo, approveDate);
        EffectiveDateHelper.DateRange dateRange = EffectiveDateHelper.calcEffectiveDates(effType, effPeriodType, effCustomFrom, effCustomTo, approveDate);

        // type của ItemPrice phải theo effectiveType đã resolve cho item (rule riêng), không phải của policy
        String itemPriceType = "PERIOD".equals(effType) ? "period" : "fix";

        try {
            String lineStatus = applyPublishMode(
                    companyId, policyId, policy, itemId, itemCode, currency, itemPriceType,
                    resultPrice, runCode, publishMode, existingOpt, requester, now,
                    itemPeriodCode, dateRange);

            lines.add(PricePublishRunLine.of(companyId, runCode, itemCode,
                    rule.getMethod(), inputJsonStr, trace, resultPrice, lineStatus,
                    "SKIPPED".equals(lineStatus) ? "PRICE_EXISTS" : null, null,
                    requester, now));

            return ConditionConstants.LINE_STATUS_SUCCESS.equals(lineStatus);
        } catch (Exception ex) {
            log.error("---> publish item={} error: {}", itemCode, ex.getMessage(), ex);
            lines.add(PricePublishRunLine.of(companyId, runCode, itemCode,
                    rule.getMethod(), inputJsonStr, trace, resultPrice, ConditionConstants.LINE_STATUS_ERROR,
                    null, ex.getMessage(), requester, now));
            return false;
        }
    }

    /**
     * Cập nhật run header (status theo success/error) + chuyển policy sang APPROVED (+ period_code) nếu run không FAILED.
     */
    private PricePublishRun finalizeRun(PricePublishRun run, PricePolicy policy,
                                        int successCount, int errorCount, String policyPeriodCode,
                                        String requester, Instant now) {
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

        // [9] Update policy state = APPROVED + period_code (nếu run không phải FAILED)
        if (!ConditionConstants.RUN_STATUS_FAILED.equals(runStatus)) {
            policy.setState(ConditionConstants.STATE_APPROVED);
            policy.setPeriodCode(policyPeriodCode);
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
                                    Optional<ItemPrice> existingOpt, String requester, Instant now,
                                    String periodCode, EffectiveDateHelper.DateRange dateRange) {
        boolean exists = existingOpt.isPresent();

        switch (publishMode) {
            case ConditionConstants.PUBLISH_MODE_SKIP_EXISTING -> {
                if (exists) return ConditionConstants.LINE_STATUS_SKIPPED;
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", (ItemPrice) null,
                        periodCode, dateRange);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
            case ConditionConstants.PUBLISH_MODE_ERROR_IF_EXISTS -> {
                if (exists) return ConditionConstants.LINE_STATUS_ERROR;
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", (ItemPrice) null,
                        periodCode, dateRange);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
            case ConditionConstants.PUBLISH_MODE_OVERRIDE_EXISTING -> {
                if (exists) {
                    ItemPrice existing = existingOpt.get();
                    ItemPrice snapshot = objectMapper.convertValue(
                            objectMapper.convertValue(existing, Map.class), ItemPrice.class);
                    ZoneId tz2 = ZoneId.of("Asia/Ho_Chi_Minh");
                    existing.setPrice(result);
                    existing.setType(priceType);
                    existing.setPublishRunCode(runCode);
                    existing.setPeriodCode(periodCode);
                    if (dateRange != null) {
                        existing.setFromDate(dateRange.from() != null ? dateRange.from().atStartOfDay(tz2).toInstant() : null);
                        existing.setToDate(dateRange.to() != null ? dateRange.to().atStartOfDay(tz2).toInstant() : null);
                    }
                    existing.setModifiedDate(now);
                    existing.setUpdateBy(requester);
                    ItemPrice saved = itemPriceRepo.save(existing);
                    historyRepo.save(ItemPriceHistory.of(companyId, saved.getId(), runCode,
                            "UPDATE", snapshot.getPrice(), result, findDiff(snapshot, saved), requester, now));
                    return ConditionConstants.LINE_STATUS_SUCCESS;
                }
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now, "INSERT", (ItemPrice) null,
                        periodCode, dateRange);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
            default -> { // EXPIRE_AND_INSERT
                ItemPrice expiredItem = null;
                if (exists) {
                    expiredItem = existingOpt.get();
                    expiredItem.setStatus(0);
                    expiredItem.setModifiedDate(now);
                    expiredItem.setUpdateBy(requester);
                    itemPriceRepo.save(expiredItem);
                }
                insertItemPrice(companyId, policyId, policy, itemId, itemCode,
                        currency, priceType, result, runCode, requester, now,
                        exists ? "EXPIRE_AND_INSERT" : "INSERT", expiredItem,
                        periodCode, dateRange);
                return ConditionConstants.LINE_STATUS_SUCCESS;
            }
        }
    }

    private Long parseLong(Object val) {
        if (val == null) return null;
        try {
            return Long.parseLong(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void insertItemPrice(Long companyId, Long policyId, PricePolicy policy,
                                 Long itemId, String itemCode, String currency, String priceType,
                                 BigDecimal price, String runCode,
                                 String requester, Instant now,
                                 String historyActionType, ItemPrice oldItemPrice,
                                 String periodCode, EffectiveDateHelper.DateRange dateRange) {
        // Khi PERIOD: fromDate/toDate lưu ngày đầu/cuối kỳ (Instant, midnight UTC+7)
        // Khi FIXED:  fromDate = approveDate, toDate = null
        ZoneId tz = ZoneId.of("Asia/Ho_Chi_Minh");
        Instant effFrom = dateRange != null && dateRange.from() != null
                ? dateRange.from().atStartOfDay(tz).toInstant()
                : (policy.getFromDate() != null ? policy.getFromDate() : now);
        Instant effTo = dateRange != null && dateRange.to() != null
                ? dateRange.to().atStartOfDay(tz).toInstant()
                : policy.getToDate();

        ItemPrice ip = ItemPrice.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .itemId(itemId)
                .itemCode(itemCode)
                .currency(currency)
                .price(price)
                .type(priceType)
                .fromDate(effFrom)
                .toDate(effTo)
                .periodCode(periodCode)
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
        BigDecimal oldPrice = oldItemPrice != null ? oldItemPrice.getPrice() : null;
        historyRepo.save(ItemPriceHistory.of(companyId, saved.getId(), runCode,
                historyActionType, oldPrice, price, findDiff(oldItemPrice, saved), requester, now));
    }

    private String toJson(Map<String, Object> map) {
        if (map == null) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return map.toString();
        }
    }

    private Map<String, Object> findDiff(ItemPrice oldItemPrice, ItemPrice newItemPrice) {
        if (oldItemPrice == null || newItemPrice == null) return Collections.emptyMap();

        Map<String, Object> diff = new HashMap<>();
        Map<String, Object> oldItemPriceMap = objectMapper.convertValue(oldItemPrice, Map.class);
        Map<String, Object> newItemPriceMap = objectMapper.convertValue(newItemPrice, Map.class);

        Set<String> allFields = new HashSet<>();
        allFields.addAll(oldItemPriceMap.keySet());
        allFields.addAll(newItemPriceMap.keySet());

        Set<String> DIFF_EXCLUDED_FIELDS = Set.of(
                "id", "companyId", "status",
                "createBy", "updateBy", "createDate", "modifiedDate",
                "price", "publishRunCode"
        );

        for (String field : allFields) {
            if (DIFF_EXCLUDED_FIELDS.contains(field)) continue;
            Object oldVal = oldItemPriceMap.get(field);
            Object newVal = newItemPriceMap.get(field);
            if (!Objects.equals(oldVal, newVal)) {
                Map<String, Object> change = new HashMap<>();
                change.put("oldValue", oldVal);
                change.put("newValue", newVal);
                diff.put(field, change);
            }
        }

        return diff;
    }
}
