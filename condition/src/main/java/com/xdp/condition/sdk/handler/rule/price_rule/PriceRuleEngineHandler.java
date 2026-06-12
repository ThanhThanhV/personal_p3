package com.xdp.condition.sdk.handler.rule.price_rule;

import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.request.PriceRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.PriceRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.dto.response.ItemPriceLookupResponse;
import com.xdp.condition.sdk.dto.response.PriceRuleApplyResponse;
import com.xdp.condition.sdk.dto.response.RuleMatchResponse;
import com.xdp.condition.sdk.handler.rule.AbstractRuleEngineHandler;
import com.xdp.condition.sdk.model.PriceRule;
import com.xdp.condition.sdk.model.PriceRuleLine;
import com.xdp.condition.sdk.repository.PriceRuleLineRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.service.ItemPriceLookupService;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.TextUtils;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PriceRuleEngineHandler extends AbstractRuleEngineHandler<
        PriceRule,
        PriceRuleLine,
        PriceRuleMatchRequest,
        PriceRuleApplyItemsRequest,
        RuleMatchResponse,
        PriceRuleApplyResponse
        > {

    @Autowired
    PriceRuleRepo priceRuleRepo;

    @Autowired
    PriceRuleLineRepo priceRuleLineRepo;

    @Autowired
    ItemPriceLookupService itemPriceLookupService;

    /*public PriceRuleEngineHandler(
            ObjectMapper objectMapper,
            RuleCandidateService candidateService,
            BusinessRuleMatchService matchService,
            RuleLineTierService ruleLineTierService,
            RuleApplyHelper helper,
            PriceRuleRepo priceRuleRepo,
            PriceRuleLineRepo priceRuleLineRepo,
            ItemPriceLookupService itemPriceLookupService
    ) {
        super(objectMapper, candidateService, matchService, ruleLineTierService, helper);
        this.priceRuleRepo = priceRuleRepo;
        this.priceRuleLineRepo = priceRuleLineRepo;
        this.itemPriceLookupService = itemPriceLookupService;
    }*/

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
        return ConditionConstants.REF_PRICE_RULE;
    }

    @Override
    protected String lineRefType() {
        return ConditionConstants.REF_PRICE_RULE_LINE;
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
    protected List<PriceRuleLine> findLines(Long cid, Collection<Long> ruleIds) {
        return priceRuleLineRepo.findByCompanyIdAndPriceRuleIdInAndStatusOrderByPriorityDesc(
                cid,
                ruleIds,
                ConditionConstants.ACTIVE
        );
    }

    @Override
    protected Long getRuleId(PriceRuleLine line) {
        return line.getPriceRuleId();
    }

    @Override
    protected RuleMatchResponse toMatchResult(PriceRule rule) {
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
    protected List<RuleApplyItemRequest> prepareItems(
            RequestContext context,
            Instant date,
            List<RuleApplyItemRequest> items
    ) {
        Map<String, ItemPriceLookupResponse> priceMap =
                itemPriceLookupService.resolveBasePrices(
                        context.getCompanyId(),
                        items,
                        date
                );

        items.forEach(item -> {
            ItemPriceLookupResponse itemPrice = priceMap.get(
                    itemPriceLookupService.buildKey(item)
            );

            if (itemPrice == null) {
                itemPrice = ItemPriceLookupResponse.notFound(item);
            }

            item.setItemPrice(itemPrice);

            if (item.getItemPriceId() == null) {
                item.setItemPriceId(itemPrice.getItemPriceId());
            }

            if (item.getAmount() == null) {
                BigDecimal basePrice = helper.nvl(itemPrice.getPrice());
                BigDecimal quantity = helper.quantity(item);

                item.setAmount(basePrice.multiply(quantity));
            }
        });

        return items;
    }

    @Override
    protected PriceRuleApplyResponse applyMatchedLine(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest,
            PriceRule rule,
            PriceRuleLine ruleLine,
            RuleLineTierDTO tier
    ) {
        ItemPriceLookupResponse itemPrice = itemRequest.getItemPrice();

        BigDecimal basePrice = itemPrice == null
                ? BigDecimal.ZERO
                : helper.nvl(itemPrice.getPrice());

        boolean priceFound = itemPrice != null
                && Boolean.TRUE.equals(itemPrice.getPriceFound());

        String priceType = tier != null
                ? tier.getActionType()
                : ruleLine.getPriceType();

        BigDecimal priceValue = tier != null
                ? tier.getActionValue()
                : ruleLine.getPriceValue();

        BigDecimal priceAmount = calculatePrice(
                basePrice,
                priceType,
                priceValue
        );

        BigDecimal finalPrice = basePrice.subtract(priceAmount);

        String priceSource = priceFound
                ? ConditionConstants.PRICE_SOURCE_PRICE_RULE
                : ConditionConstants.PRICE_SOURCE_ITEM_PRICE_NOT_FOUND;

        return PriceRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .itemPriceId(itemPrice == null ? null : itemPrice.getItemPriceId())
                .itemPrice(itemPrice)
                .basePrice(basePrice)
                .priceAmount(priceAmount)
                .finalPrice(finalPrice)
                .priceFound(priceFound)
                .priceSource(priceSource)
                .priceRuleId(rule.getId())
                .priceRuleCode(rule.getCode())
                .priceRuleName(rule.getName())
                .priceRuleLineId(ruleLine.getId())
                .priceType(priceType)
                .priceValue(priceValue)
                .build();
    }

    /*@Override
    protected PriceRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest
    ) {
        ItemPriceLookupResponse itemPrice = itemRequest.getItemPrice();

        BigDecimal basePrice = itemPrice == null
                ? BigDecimal.ZERO
                : helper.nvl(itemPrice.getPrice());

        boolean priceFound = itemPrice != null
                && Boolean.TRUE.equals(itemPrice.getPriceFound());

        String priceSource = priceFound
                ? ConditionConstants.PRICE_SOURCE_ITEM_PRICE
                : ConditionConstants.PRICE_SOURCE_ITEM_PRICE_NOT_FOUND;

        return PriceRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .itemPriceId(itemPrice == null ? null : itemPrice.getItemPriceId())
                .itemPrice(itemPrice)
                .basePrice(basePrice)
                .finalPrice(basePrice)
                .priceFound(priceFound)
                .priceSource(priceSource)
                .priceType(ConditionConstants.PRICE_LIST)
                .priceValue(basePrice)
                .build();
    }*/

    @Override
    protected PriceRuleApplyResponse buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest
    ) {
        ItemPriceLookupResponse itemPrice = itemRequest.getItemPrice();

        boolean validItemPrice = itemPrice != null
                && (
                Objects.equals(itemRequest.getItemId(), itemPrice.getItemId())
                        || TextUtils.equalsIgnoreCase(itemRequest.getItemCode(), itemPrice.getItemCode())
        );

        BigDecimal basePrice = validItemPrice
                ? helper.nvl(itemPrice.getPrice())
                : BigDecimal.ZERO;

        boolean priceFound = validItemPrice
                && Boolean.TRUE.equals(itemPrice.getPriceFound());

        String priceSource = priceFound
                ? ConditionConstants.PRICE_SOURCE_ITEM_PRICE
                : ConditionConstants.PRICE_SOURCE_ITEM_PRICE_NOT_FOUND;

        return PriceRuleApplyResponse.builder()
                .itemId(itemRequest.getItemId())
                .itemCode(itemRequest.getItemCode())
                .itemGroupCode(itemRequest.getItemGroupCode())
                .quantity(helper.quantity(itemRequest))
                .itemPriceId(validItemPrice ? itemPrice.getItemPriceId() : null)
                .itemPrice(validItemPrice ? itemPrice : null)
                .basePrice(basePrice)
                .priceAmount(BigDecimal.ZERO)
                .finalPrice(basePrice)
                .priceFound(priceFound)
                .priceSource(priceSource)
                .priceRuleId(null)
                .priceRuleCode(null)
                .priceRuleName(null)
                .priceRuleLineId(null)
                .priceType(ConditionConstants.PRICE_LIST)
                .priceValue(BigDecimal.ZERO)
                .resetRule(true)
                .build();
    }

    private BigDecimal calculatePrice(
            BigDecimal basePrice,
            String priceType,
            BigDecimal value
    ) {
        BigDecimal safeBasePrice = helper.nvl(basePrice);

        if (priceType == null || priceType.isBlank()) {
            return safeBasePrice;
        }

        if (ConditionConstants.PRICE_LIST.equals(priceType)) {
            return safeBasePrice;
        }

        if (value == null) {
            return safeBasePrice;
        }

        BigDecimal result = switch (priceType) {
            case ConditionConstants.FIX_PRICE,
                 ConditionConstants.FIX_PRICE_VALUE -> value;
            case ConditionConstants.PERCENT -> helper.percent(safeBasePrice, value);
            case ConditionConstants.AMOUNT -> safeBasePrice.subtract(value);
            default -> safeBasePrice;
        };

        return result.max(BigDecimal.ZERO);
    }

}