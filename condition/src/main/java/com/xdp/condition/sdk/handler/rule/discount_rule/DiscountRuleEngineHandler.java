package com.xdp.condition.sdk.handler.rule.discount_rule;

import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.request.DiscountRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.DiscountRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.DiscountRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.handler.rule.AbstractRuleEngineHandler;
import com.xdp.condition.sdk.model.DiscountRule;
import com.xdp.condition.sdk.model.DiscountRuleLine;
import com.xdp.condition.sdk.repository.DiscountRuleLineRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Component
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleEngineHandler extends AbstractRuleEngineHandler<
        DiscountRule,
        DiscountRuleLine,
        DiscountRuleMatchRequest,
        DiscountRuleApplyItemsRequest,
        RuleMatchResponse,
        DiscountRuleApplyResponse
        > {

    @Autowired
    DiscountRuleRepo discountRuleRepo;

    @Autowired
    DiscountRuleLineRepo discountRuleLineRepo;

    /*public DiscountRuleEngineHandler(
            ObjectMapper objectMapper,
            RuleCandidateService candidateService,
            BusinessRuleMatchService matchService,
            RuleLineTierService ruleLineTierService,
            RuleApplyHelper helper,
            DiscountRuleRepo discountRuleRepo,
            DiscountRuleLineRepo discountRuleLineRepo
    ) {
        super(objectMapper, candidateService, matchService, ruleLineTierService, helper);
        this.discountRuleRepo = discountRuleRepo;
        this.discountRuleLineRepo = discountRuleLineRepo;
    }*/

    @Override
    public ConditionConstants.RuleEngineType getType() {
        return ConditionConstants.RuleEngineType.DISCOUNT;
    }

    @Override
    protected Class<DiscountRuleMatchRequest> matchRequestClass() {
        return DiscountRuleMatchRequest.class;
    }

    @Override
    protected Class<DiscountRuleApplyItemsRequest> applyRequestClass() {
        return DiscountRuleApplyItemsRequest.class;
    }

    @Override
    protected String ruleRefType() {
        return ConditionConstants.REF_DISCOUNT_RULE;
    }

    @Override
    protected String lineRefType() {
        return ConditionConstants.REF_DISCOUNT_RULE_LINE;
    }

    @Override
    protected List<DiscountRule> findActiveRules(Long cid, Instant date) {
        return discountRuleRepo.findActiveRules(cid, date);
    }

    @Override
    protected List<DiscountRule> findActiveCandidateRules(Long cid, Collection<Long> ids, Instant date) {
        return discountRuleRepo.findActiveCandidateRules(cid, ids, date);
    }

    @Override
    protected List<DiscountRule> findActiveRulesByIds(Long cid, Collection<Long> ids, Instant date) {
        return discountRuleRepo.findActiveByIds(cid, ids, date);
    }

    @Override
    protected List<DiscountRuleLine> findLines(Long cid, Collection<Long> ruleIds) {
        return discountRuleLineRepo.findByCompanyIdAndDiscountRuleIdInAndStatusOrderByPriorityDesc(
                cid,
                ruleIds,
                ConditionConstants.ACTIVE
        );
    }

    @Override
    protected Long getRuleId(DiscountRuleLine line) {
        return line.getDiscountRuleId();
    }

    @Override
    protected RuleMatchResponse toMatchResult(DiscountRule rule) {
        return RuleMatchResponse.of(rule);
    }

    @Override
    protected RuleMatchResponse markDefaultSelected(
            RuleMatchResponse response,
            int rank
    ) {
        response.setRank(rank);
        response.setDefaultSelected(rank == 1);
        response.setDefaultReason(rank == 1 ? ConditionConstants.RANK : null);
        return response;
    }

    @Override
    protected DiscountRuleApplyResponse applyMatchedLine(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest,
            DiscountRule rule,
            DiscountRuleLine ruleLine,
            RuleLineTierDTO tier
    ) {
        BigDecimal baseAmount = resolveBaseAmount(itemRequest);

        String discountType = tier != null && ObjectUtils.isNotEmpty(tier.getActionType())
                ? tier.getActionType()
                : ruleLine.getDiscountType();

        BigDecimal discountValue = tier != null && tier.getActionValue() != null
                ? tier.getActionValue()
                : ruleLine.getDiscountValue();

        BigDecimal discountAmount = calculateDiscount(
                baseAmount,
                discountType,
                discountValue
        );

        BigDecimal finalAmount = baseAmount.subtract(discountAmount);

        return DiscountRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .baseAmount(baseAmount)
                .discountAmount(discountAmount)
                .finalAmount(finalAmount)
                .totalAmount(finalAmount.multiply(helper.quantity(itemRequest)))
                .discountRuleId(rule.getId())
                .discountRuleCode(rule.getCode())
                .discountRuleName(rule.getName())
                .discountRuleLineId(ruleLine.getId())
                .discountType(discountType)
                .discountValue(discountValue)
                .build();
    }

    /*@Override
    protected DiscountRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest
    ) {
        BigDecimal baseAmount = resolveBaseAmount(itemRequest);

        return DiscountRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .baseAmount(baseAmount)
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(baseAmount)
                .build();
    }*/

    @Override
    protected DiscountRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest
    ) {
        BigDecimal baseAmount = helper.nvl(itemRequest.getAmount());

        return DiscountRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .baseAmount(baseAmount)
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(baseAmount)
                .discountType(null)
                .discountValue(BigDecimal.ZERO)
                .resetRule(true)
                .build();
    }

    private BigDecimal resolveBaseAmount(RuleApplyItemRequest item) {
        if (item.getAmount() != null) {
            return item.getAmount();
        }

        return helper.nvl(item.getOriginalPrice())
                .multiply(helper.quantity(item));
    }

    private BigDecimal calculateDiscount(
            BigDecimal baseAmount,
            String discountType,
            BigDecimal value
    ) {
        BigDecimal safeBaseAmount = helper.nvl(baseAmount);

        if (ObjectUtils.isEmpty(discountType) || value == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal result = switch (discountType) {
            case ConditionConstants.PERCENT -> helper.percent(safeBaseAmount, value);
            case ConditionConstants.AMOUNT -> value;
            case ConditionConstants.FIX_PRICE_VALUE -> safeBaseAmount.subtract(value);
            default -> BigDecimal.ZERO;
        };

        if (result.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }

        // Giam gia khong duoc phep vuot qua so tien goc, neu vuot qua la bi sai
        return result.min(safeBaseAmount);
    }

}