package com.xdp.condition.sdk.handler.rule.price_rule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.request.PriceRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.PriceRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.PriceRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.handler.rule.AbstractRuleEngineHandler;
import com.xdp.condition.sdk.model.PriceRule;
import com.xdp.condition.sdk.model.PriceRuleItem;
import com.xdp.condition.sdk.repository.PriceRuleItemRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.service.BusinessRuleMatchService;
import com.xdp.condition.sdk.service.ItemPriceLookupService;
import com.xdp.condition.sdk.service.RuleCandidateService;
import com.xdp.condition.sdk.service.RuleItemTransactionConditionService;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleApplyHelper;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Component
public class PriceRuleEngineHandler extends AbstractRuleEngineHandler<
        PriceRule,
        PriceRuleItem,
        PriceRuleMatchRequest,
        PriceRuleApplyItemsRequest,
        RuleMatchResponse,
        PriceRuleApplyResponse
        > {

    private final PriceRuleRepo priceRuleRepo;
    private final PriceRuleItemRepo priceRuleItemRepo;
    private final ItemPriceLookupService itemPriceLookupService;

    public PriceRuleEngineHandler(
            ObjectMapper objectMapper,
            RuleCandidateService candidateService,
            BusinessRuleMatchService matchService,
            RuleItemTransactionConditionService transactionConditionService,
            RuleApplyHelper helper,
            PriceRuleRepo priceRuleRepo,
            PriceRuleItemRepo priceRuleItemRepo,
            ItemPriceLookupService itemPriceLookupService
    ) {
        super(objectMapper, candidateService, matchService, transactionConditionService, helper);
        this.priceRuleRepo = priceRuleRepo;
        this.priceRuleItemRepo = priceRuleItemRepo;
        this.itemPriceLookupService = itemPriceLookupService;
    }

    @Override
    public ConditionConstants.RuleEngineType getType() {
        return ConditionConstants.RuleEngineType.PRICE;
    }

    @Override
    protected Class<PriceRuleMatchRequest> matchRequestClass() {
        return PriceRuleMatchRequest.class;
    }

    @Override
    protected Class<PriceRuleApplyItemsRequest> applyRequestClass() {
        return PriceRuleApplyItemsRequest.class;
    }

    @Override
    protected String ruleRefType() {
        return RuleConstants.REF_PRICE_RULE;
    }

    @Override
    protected String itemRefType() {
        return RuleConstants.REF_PRICE_RULE_ITEM;
    }

    @Override
    protected List<PriceRule> findActiveRules(Long cid, Instant date) {
        return priceRuleRepo.findActiveRules(cid, date);
    }

    @Override
    protected List<PriceRule> findActiveCandidateRules(Long cid, Collection<Long> ids, Instant date) {
        return priceRuleRepo.findActiveCandidateRules(cid, ids, date);
    }

    @Override
    protected List<PriceRule> findActiveRulesByIds(Long cid, Collection<Long> ids, Instant date) {
        return priceRuleRepo.findActiveByIds(cid, ids, date);
    }

    @Override
    protected List<PriceRuleItem> findItems(Long cid, Collection<Long> ruleIds) {
        return priceRuleItemRepo.findByCompanyIdAndPriceRuleIdInAndStatusOrderByPriorityDesc(
                cid,
                ruleIds,
                RuleConstants.ACTIVE
        );
    }

    @Override
    protected Long getRuleId(PriceRuleItem item) {
        return item.getPriceRuleId();
    }

    @Override
    protected RuleMatchResponse toMatchResult(PriceRule rule) {
        return RuleMatchResponse.of(rule);
    }

    @Override
    protected PriceRuleApplyResponse applyMatchedItem(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest requestItem,
            PriceRule rule,
            PriceRuleItem ruleItem,
            RuleItemTransactionConditionDTO condition
    ) {
        BigDecimal basePrice = itemPriceLookupService.resolveBasePrice(
                context.getCompanyId(),
                requestItem,
                date
        );

        String priceType = condition != null
                ? condition.getActionType()
                : ruleItem.getPriceType();

        BigDecimal priceValue = condition != null
                ? condition.getActionValue()
                : ruleItem.getPriceValue();

        BigDecimal finalPrice = calculatePrice(basePrice, priceType, priceValue);

        return PriceRuleApplyResponse.builder()
                .itemId(requestItem.getItemId())
                .itemCode(requestItem.getItemCode())
                .itemPriceId(requestItem.getItemPriceId())
                .itemGroup(requestItem.getItemGroup())
                .quantity(helper.quantity(requestItem))
                .basePrice(basePrice)
                .finalPrice(finalPrice)
                .priceRuleId(rule.getId())
                .priceRuleCode(rule.getCode())
                .priceRuleName(rule.getName())
                .priceRuleItemId(ruleItem.getId())
                .priceType(priceType)
                .priceValue(priceValue)
                .build();
    }

    @Override
    protected PriceRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest item
    ) {
        BigDecimal basePrice = itemPriceLookupService.resolveBasePrice(
                context.getCompanyId(),
                item,
                date
        );

        return PriceRuleApplyResponse.builder()
                .itemId(item.getItemId())
                .itemCode(item.getItemCode())
                .itemPriceId(item.getItemPriceId())
                .itemGroup(item.getItemGroup())
                .quantity(helper.quantity(item))
                .basePrice(basePrice)
                .finalPrice(basePrice)
                .build();
    }

    private BigDecimal calculatePrice(
            BigDecimal basePrice,
            String priceType,
            BigDecimal value
    ) {
        basePrice = helper.nvl(basePrice);

        if (value == null) {
            return basePrice;
        }

        return switch (priceType) {
            case "FIX_PRICE", "FIX_PRICE_VALUE" -> value;
            case "PERCENT" -> helper.percent(basePrice, value);
            case "AMOUNT" -> basePrice.subtract(value);
            default -> value;
        };
    }
}