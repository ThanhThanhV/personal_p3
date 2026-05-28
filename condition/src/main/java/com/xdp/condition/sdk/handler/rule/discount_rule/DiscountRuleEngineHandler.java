package com.xdp.condition.sdk.handler.rule.discount_rule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.request.DiscountRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.DiscountRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.DiscountRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.handler.rule.AbstractRuleEngineHandler;
import com.xdp.condition.sdk.model.DiscountRule;
import com.xdp.condition.sdk.model.DiscountRuleItem;
import com.xdp.condition.sdk.repository.DiscountRuleItemRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.service.BusinessRuleMatchService;
import com.xdp.condition.sdk.service.RuleCandidateService;
import com.xdp.condition.sdk.service.RuleItemTransactionConditionService;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleApplyHelper;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Component
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleEngineHandler extends AbstractRuleEngineHandler<
        DiscountRule,
        DiscountRuleItem,
        DiscountRuleMatchRequest,
        DiscountRuleApplyItemsRequest,
        RuleMatchResponse,
        DiscountRuleApplyResponse
        > {

    final DiscountRuleRepo discountRuleRepo;
    final DiscountRuleItemRepo discountRuleItemRepo;

    public DiscountRuleEngineHandler(
            ObjectMapper objectMapper,
            RuleCandidateService candidateService,
            BusinessRuleMatchService matchService,
            RuleItemTransactionConditionService transactionConditionService,
            RuleApplyHelper helper,
            DiscountRuleRepo discountRuleRepo,
            DiscountRuleItemRepo discountRuleItemRepo
    ) {
        super(objectMapper, candidateService, matchService, transactionConditionService, helper);
        this.discountRuleRepo = discountRuleRepo;
        this.discountRuleItemRepo = discountRuleItemRepo;
    }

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
        return RuleConstants.REF_DISCOUNT_RULE;
    }

    @Override
    protected String itemRefType() {
        return RuleConstants.REF_DISCOUNT_RULE_ITEM;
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
    protected List<DiscountRuleItem> findItems(Long cid, Collection<Long> ruleIds) {
        return discountRuleItemRepo.findByCompanyIdAndDiscountRuleIdInAndStatusOrderByPriorityDesc(
                cid,
                ruleIds,
                RuleConstants.ACTIVE
        );
    }

    @Override
    protected Long getRuleId(DiscountRuleItem item) {
        return item.getDiscountRuleId();
    }

    @Override
    protected RuleMatchResponse toMatchResult(DiscountRule rule) {
        return RuleMatchResponse.of(rule);
    }

    @Override
    protected DiscountRuleApplyResponse applyMatchedItem(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest requestItem,
            DiscountRule rule,
            DiscountRuleItem ruleItem,
            RuleItemTransactionConditionDTO condition
    ) {
        BigDecimal baseAmount = resolveBaseAmount(requestItem);

        String discountType = condition != null
                ? condition.getActionType()
                : ruleItem.getDiscountType();

        BigDecimal discountValue = condition != null
                ? condition.getActionValue()
                : ruleItem.getDiscountValue();

        BigDecimal discountAmount = calculateDiscount(baseAmount, discountType, discountValue);

        return DiscountRuleApplyResponse.builder()
                .itemId(requestItem.getItemId())
                .itemCode(requestItem.getItemCode())
                .itemPriceId(requestItem.getItemPriceId())
                .itemGroup(requestItem.getItemGroup())
                .quantity(helper.quantity(requestItem))
                .baseAmount(baseAmount)
                .discountAmount(discountAmount)
                .finalAmount(baseAmount.subtract(discountAmount))
                .discountRuleId(rule.getId())
                .discountRuleCode(rule.getCode())
                .discountRuleName(rule.getName())
                .discountRuleItemId(ruleItem.getId())
                .discountType(discountType)
                .discountValue(discountValue)
                .build();
    }

    @Override
    protected DiscountRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest item
    ) {
        BigDecimal baseAmount = resolveBaseAmount(item);

        return DiscountRuleApplyResponse.builder()
                .itemId(item.getItemId())
                .itemCode(item.getItemCode())
                .itemPriceId(item.getItemPriceId())
                .itemGroup(item.getItemGroup())
                .quantity(helper.quantity(item))
                .baseAmount(baseAmount)
                .discountAmount(BigDecimal.ZERO)
                .finalAmount(baseAmount)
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
        baseAmount = helper.nvl(baseAmount);

        if (value == null) {
            return BigDecimal.ZERO;
        }

        return switch (discountType) {
            case "PERCENT" -> helper.percent(baseAmount, value);
            case "AMOUNT" -> value;
            case "FIX_PRICE", "FIX_PRICE_VALUE" -> baseAmount.subtract(value);
            default -> BigDecimal.ZERO;
        };
    }

}