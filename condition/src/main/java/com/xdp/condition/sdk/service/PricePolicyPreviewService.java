package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.FormulaItemResult;
import com.xdp.condition.sdk.dto.PreviewLineResult;
import com.xdp.condition.sdk.dto.PricePolicyItemEffectiveDTO;
import com.xdp.condition.sdk.dto.PricePolicyPreviewResponse;
import com.xdp.condition.sdk.utils.EffectiveDateHelper;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.model.PricePolicyRule;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
import com.xdp.condition.sdk.repository.PricePolicyRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.EntityNotFoundException;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PricePolicyPreviewService {

    private static final Logger log = LoggerFactory.getLogger(PricePolicyPreviewService.class);

    private final PricePolicyRepo policyRepo;
    private final PricePolicyRuleRepo ruleRepo;
    private final PriceDataSourceRepo dataSourceRepo;
    private final ConditionPayloadBuilder conditionPayloadBuilder;
    private final EventService eventService;
    private final ItemPriceRepo itemPriceRepo;
    private final PriceCalculationEngine engine;
    private final PricePolicyItemEffectiveService itemEffectiveService;
    private final FormulaCalculationService formulaCalculationService;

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

        // [2b] FORMULA: item đến từ inner-join các nguồn biến → bỏ qua nguồn chính của policy
        if (ConditionConstants.FORMULA.equals(rule.getMethod())) {
            return previewFormula(ctx, policy, rule);
        }

        // [3] Load data source từ rule.sourceCode (nguồn dữ liệu tính giá)
        PriceDataSource dataSource = dataSourceRepo
                .findByCompanyIdAndSourceCode(companyId, rule.getSourceCode())
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, rule.getSourceCode()));

        // [4] Build payload and wrap as { "data": flatPayload } — preserve all keys as-is
        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policyId);
        if (flatPayload.isEmpty()) {
            return buildResponse(policy.getCode(), new JsonObject(), List.of(
                    PreviewLineResult.builder()
                            .method(rule.getMethod())
                            .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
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
                            .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
                            .errorCode("EVENT_API_ERROR")
                            .errorMessage(e.getMessage())
                            .build()
            ));
        }

        // [6] Per-row: tính giá, dùng row.itemCode làm identifier
        String publishMode = policy.getPublishMode();
        String currency = policy.getCurrency();
        boolean isFormula = "FORMULA".equals(rule.getMethod());
        LocalDate ref = LocalDate.now();
        List<PreviewLineResult> lines = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            PreviewLineResult line = calculateLine(row, rule);
            applyPublishModeWarning(line, companyId, publishMode, currency);
            if (isFormula) {
                log.warn("[Preview][FORMULA] Item effective resolution skipped for itemCode={} policyId={} — FORMULA not yet supported",
                        row.get("itemCode"), policyId);
            } else {
                resolveEffectiveForLine(line, companyId, policyId, policy, row, ref);
            }
            lines.add(line);
        }

        return buildResponse(policy.getCode(), wrappedPayload, lines);
    }

    /**
     * Preview cho method FORMULA — không fetch nguồn chính của policy.
     * Item được sinh từ inner-join các nguồn biến (FormulaCalculationService); mỗi item → một preview line.
     */
    private PricePolicyPreviewResponse previewFormula(RequestContext ctx, PricePolicy policy, PricePolicyRule rule) {
        Long companyId = ctx.getCompanyId();

        // Payload từ condition của rule — dùng cho response + guard CONDITION_EMPTY
        JsonObject flatPayload = conditionPayloadBuilder.build(companyId, "PRICE_POLICY", policy.getId());
        if (flatPayload.isEmpty()) {
            return buildResponse(policy.getCode(), new JsonObject(), List.of(
                    PreviewLineResult.builder()
                            .method(rule.getMethod())
                            .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
                            .errorCode("CONDITION_EMPTY")
                            .errorMessage("No condition index rows found — payload would fetch all data unbounded")
                            .build()
            ));
        }
        JsonObject wrappedPayload = new JsonObject().put("data", flatPayload);

        List<FormulaItemResult> results = formulaCalculationService.calculateAll(ctx, policy, rule);

        Long policyId = policy.getId();
        String publishMode = policy.getPublishMode();
        String currency = policy.getCurrency();
        LocalDate ref = LocalDate.now();
        List<PreviewLineResult> lines = new ArrayList<>();
        for (FormulaItemResult r : results) {
            PreviewLineResult line = toFormulaPreviewLine(r, rule.getMethod());
            applyPublishModeWarning(line, companyId, publishMode, currency);
            // Dimension chỉ có khi key nằm trong joinField; ngược lại null → resolve theo itemCode + policy (giống publish)
            if (r.isSuccess()) {
                resolveEffectiveForLine(line, companyId, policyId, policy,
                        r.itemCode(), r.itemGroupId(), r.categoryId(), r.brandId(), ref);
            }
            lines.add(line);
        }
        return buildResponse(policy.getCode(), wrappedPayload, lines);
    }

    private PreviewLineResult toFormulaPreviewLine(FormulaItemResult r, String method) {
        if (r.isSuccess()) {
            return PreviewLineResult.builder()
                    .itemId(r.itemId())
                    .itemCode(r.itemCode())
                    .method(method)
                    .resolvedVariables(r.resolvedVariables())
                    .trace(r.trace())
                    .resultPrice(r.price())
                    .lineStatus(ConditionConstants.LINE_STATUS_SUCCESS)
                    .build();
        }
        return PreviewLineResult.builder()
                .itemId(r.itemId())
                .itemCode(r.itemCode())
                .method(method)
                .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
                .errorCode(r.errorCode())
                .errorMessage(r.errorMessage())
                .build();
    }

    private PreviewLineResult calculateLine(Map<String, Object> row, PricePolicyRule rule) {
        String itemName = row.get("itemName") != null ? String.valueOf(row.get("itemName")) : null;
        String itemCode = row.get("itemCode") != null ? String.valueOf(row.get("itemCode")) : null;
        Long itemId = parseLong(row.get("itemId"));
        String method = rule.getMethod();

        PriceCalculationEngine.CalculationResult calc = engine.calculate(row, rule);
        if (!calc.isSuccess()) {
            return PreviewLineResult.builder()
                    .itemId(itemId)
                    .itemCode(itemCode)
                    .itemName(itemName)
                    .method(method)
                    .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
                    .errorCode(calc.errorCode())
                    .errorMessage(calc.errorMessage())
                    .build();
        }
        return PreviewLineResult.builder()
                .itemId(itemId)
                .itemCode(itemCode)
                .itemName(itemName).method(method)
                .resolvedVariables(calc.resolvedVariables())
                .trace(calc.trace())
                .resultPrice(calc.price())
                .lineStatus(ConditionConstants.LINE_STATUS_SUCCESS)
                .build();
    }

    /**
     * Kiểm tra item đã có giá trong item_price chưa và gán warnCode/lineStatus
     * dựa trên publishMode của policy. Không ghi DB.
     */
    private void applyPublishModeWarning(PreviewLineResult line, Long companyId, String publishMode, String currency) {
        if (publishMode == null) return;
        if (line.getItemId() == null && line.getItemCode() == null) return;
        // Chỉ apply warning nếu tính giá thành công
        if (ConditionConstants.LINE_STATUS_ERROR.equals(line.getLineStatus())) return;

        // Lấy giá đang có hiệu lực theo currency của policy — period ưu tiên hơn fix.
        // Dùng đúng query như publish (PricePublishRunService.persistCalculatedItem): itemId là source of truth,
        // chỉ fallback theo itemCode khi nguồn dữ liệu không trả về itemId.
        String effectiveCurrency = (currency != null) ? currency : "#";
        Optional<ItemPrice> existingOpt = (line.getItemId() != null
                ? itemPriceRepo.findActivePricesByItemId(
                        companyId, List.of(line.getItemId()), List.of(effectiveCurrency), Instant.now())
                : itemPriceRepo.findActivePrices(
                        companyId, List.of(line.getItemCode()), List.of(effectiveCurrency), Instant.now())
        ).stream().findFirst();
        if (existingOpt.isEmpty()) return;
        BigDecimal existingPrice = existingOpt.get().getPrice();

        switch (publishMode) {
            case ConditionConstants.PUBLISH_MODE_ERROR_IF_EXISTS -> {
                line.setLineStatus(ConditionConstants.LINE_STATUS_ERROR);
                line.setErrorCode("PRICE_EXISTS");
                line.setErrorMessage("Giá đã tồn tại — Approve sẽ fail cho item này");
                line.setExistingPrice(existingPrice);
            }
            case ConditionConstants.PUBLISH_MODE_SKIP_EXISTING -> {
                line.setLineStatus(ConditionConstants.LINE_STATUS_WARN);
                line.setWarnCode("PRICE_EXISTS");
                line.setWarnMessage("Giá đã tồn tại — sẽ bị bỏ qua khi Approve");
                line.setExistingPrice(existingPrice);
            }
            case ConditionConstants.PUBLISH_MODE_EXPIRE_AND_INSERT -> {
                line.setWarnCode("PRICE_WILL_EXPIRE");
                line.setWarnMessage("Giá cũ " + existingPrice + " sẽ bị expire khi Approve");
                line.setExistingPrice(existingPrice);
            }
            case ConditionConstants.PUBLISH_MODE_OVERRIDE_EXISTING -> {
                line.setWarnCode("PRICE_WILL_OVERRIDE");
                line.setWarnMessage("Giá cũ " + existingPrice + " sẽ bị ghi đè khi Approve");
                line.setExistingPrice(existingPrice);
            }
        }
    }

    /**
     * Xác định cấu hình hiệu lực cho từng dòng item theo priority chain và gán vào PreviewLineResult.
     * ITEM > ITEM_GROUP > CATEGORY > BRAND > INHERIT (policy default)
     */
    private void resolveEffectiveForLine(PreviewLineResult line, Long companyId, Long policyId,
                                         PricePolicy policy, Map<String, Object> row, LocalDate ref) {
        resolveEffectiveForLine(line, companyId, policyId, policy,
                (String) row.get("itemCode"), parseLong(row.get("itemGroupId")),
                parseLong(row.get("categoryId")), parseLong(row.get("brandId")), ref);
    }

    /**
     * Resolve hiệu lực theo dimension đã parse sẵn — dùng chung cho luồng row (simple) và FORMULA.
     */
    private void resolveEffectiveForLine(PreviewLineResult line, Long companyId, Long policyId,
                                         PricePolicy policy, String itemCode, Long itemGroupId,
                                         Long categoryId, Long brandId, LocalDate ref) {
        PricePolicyItemEffectiveDTO effective =
                itemEffectiveService.resolveForItem(companyId, policyId, itemCode, itemGroupId, categoryId, brandId);

        String effectiveType;
        String periodType;
        LocalDate customFrom;
        LocalDate customTo;
        String matchedScope;

        if (effective != null) {
            effectiveType = effective.getEffectiveType();
            periodType = effective.getPeriodType();
            customFrom = effective.getCustomFrom();
            customTo = effective.getCustomTo();
            matchedScope = effective.getScope();
        } else {
            effectiveType = policy.getEffectiveType();
            periodType = policy.getPeriodType();
            // CUSTOM: fromDate/toDate của policy lưu ngày đầu/cuối kỳ
            customFrom = EffectiveDateHelper.toLocalDate(policy.getFromDate());
            customTo = EffectiveDateHelper.toLocalDate(policy.getToDate());
            matchedScope = "INHERIT";
        }

        String periodCode = EffectiveDateHelper.calcPeriodCode(effectiveType, periodType, customFrom, customTo, ref);
        EffectiveDateHelper.DateRange range = EffectiveDateHelper.calcEffectiveDates(effectiveType, periodType, customFrom, customTo, ref);

        line.setMatchedScope(matchedScope);
        line.setPeriodCode(periodCode);
        line.setEffectiveFrom(range.from());
        line.setEffectiveTo(range.to());
    }

    private Long parseLong(Object val) {
        if (val == null) return null;
        try {
            return Long.parseLong(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private PricePolicyPreviewResponse buildResponse(String policyCode, JsonObject payload,
                                                     List<PreviewLineResult> lines) {
        // WARN vẫn tính được giá → count vào successCount
        long successCount = lines.stream()
                .filter(l -> ConditionConstants.LINE_STATUS_SUCCESS.equals(l.getLineStatus()) || ConditionConstants.LINE_STATUS_WARN.equals(l.getLineStatus()))
                .count();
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
