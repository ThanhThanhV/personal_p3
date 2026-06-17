package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PreviewLineResult;
import com.xdp.condition.sdk.dto.PricePolicyPreviewResponse;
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
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PricePolicyPreviewService {

    private final PricePolicyRepo         policyRepo;
    private final PricePolicyRuleRepo     ruleRepo;
    private final PriceDataSourceRepo     dataSourceRepo;
    private final ConditionPayloadBuilder conditionPayloadBuilder;
    private final EventService            eventService;
    private final ItemPriceRepo           itemPriceRepo;
    private final PriceCalculationEngine  engine;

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

        // [6] Per-row: tính giá, dùng row.itemId làm identifier
        String publishMode = policy.getPublishMode();
        List<PreviewLineResult> lines = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            PreviewLineResult line = calculateLine(row, rule);
            applyPublishModeWarning(line, companyId, publishMode);
            lines.add(line);
        }

        return buildResponse(policy.getCode(), wrappedPayload, lines);
    }

    private PreviewLineResult calculateLine(Map<String, Object> row, PricePolicyRule rule) {
        String itemId   = row.get("itemId")   != null ? String.valueOf(row.get("itemId"))   : null;
        String itemName = row.get("itemName") != null ? String.valueOf(row.get("itemName")) : null;
        String itemCode = row.get("itemCode") != null ? String.valueOf(row.get("itemCode")) : null;
        String method   = rule.getMethod();

        PriceCalculationEngine.CalculationResult calc = engine.calculate(row, rule);
        if (!calc.isSuccess()) {
            return PreviewLineResult.builder()
                    .itemId(itemId).itemCode(itemCode).itemName(itemName).method(method)
                    .lineStatus(ConditionConstants.LINE_STATUS_ERROR)
                    .errorCode(calc.errorCode())
                    .errorMessage(calc.errorMessage())
                    .build();
        }
        return PreviewLineResult.builder()
                .itemId(itemId).itemCode(itemCode).itemName(itemName).method(method)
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
    private void applyPublishModeWarning(PreviewLineResult line, Long companyId, String publishMode) {
        if (line.getItemId() == null || publishMode == null) return;
        // Chỉ apply warning nếu tính giá thành công
        if (ConditionConstants.LINE_STATUS_ERROR.equals(line.getLineStatus())) return;

        Long itemId;
        try {
            itemId = Long.valueOf(line.getItemId());
        } catch (NumberFormatException e) {
            return;
        }

        // Query: item đã có bất kỳ giá nào chưa? (id=-1 → không loại trừ record nào)
        boolean exists = itemPriceRepo.checkExistItemPriceFix(companyId, itemId, -1L);
        if (!exists) return;

        // Lấy giá hiện hành đầu tiên để hiển thị so sánh
        BigDecimal existingPrice = itemPriceRepo.getList(companyId, List.of(itemId), "#", null)
                .stream().findFirst().map(ItemPrice::getPrice).orElse(null);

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
