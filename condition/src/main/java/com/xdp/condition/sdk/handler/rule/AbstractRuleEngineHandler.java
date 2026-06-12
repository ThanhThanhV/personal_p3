package com.xdp.condition.sdk.handler.rule;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.request.BaseRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.BaseRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.model.BaseRule;
import com.xdp.condition.sdk.model.BaseRuleLine;
import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.repository.BusinessRuleConditionRepo;
import com.xdp.condition.sdk.service.BusinessRuleMatchService;
import com.xdp.condition.sdk.service.RuleCandidateService;
import com.xdp.condition.sdk.service.RuleLineTierService;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.RuleApplyHelper;
import com.xdp.lib.dto.RequestContext;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public abstract class AbstractRuleEngineHandler<
        H extends BaseRule,
        L extends BaseRuleLine,
        MATCH_REQ extends BaseRuleMatchRequest,
        APPLY_REQ extends BaseRuleApplyItemsRequest,
        MATCH_RES,
        APPLY_RES
        > implements RuleEngineHandler {

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected BusinessRuleConditionRepo businessRuleConditionRepo;

    @Autowired
    protected RuleCandidateService candidateService;

    @Autowired
    protected BusinessRuleMatchService matchService;

    @Autowired
    protected RuleLineTierService ruleLineTierService;

    @Autowired
    protected RuleApplyHelper helper;

    protected abstract Class<MATCH_REQ> matchRequestClass();

    protected abstract Class<APPLY_REQ> applyRequestClass();

    protected abstract String ruleRefType();

    /**
     * PRICE_RULE_LINE / DISCOUNT_RULE_LINE
     */
    protected abstract String lineRefType();

    protected abstract List<H> findActiveRules(Long cid, Instant date);

    protected abstract List<H> findActiveCandidateRules(
            Long cid,
            Collection<Long> ids,
            Instant date
    );

    protected abstract List<H> findActiveRulesByIds(Long cid, Collection<Long> ids, Instant date);

    protected abstract List<L> findLines(Long cid, Collection<Long> ruleIds);

    protected abstract Long getRuleId(L line);

    protected abstract MATCH_RES toMatchResult(H rule);

    protected abstract APPLY_RES applyMatchedLine(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest requestItem,
            H rule,
            L line,
            RuleLineTierDTO tier
    );

    protected abstract APPLY_RES buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest
    );

    @Override
    public Object match(RequestContext context, JsonNode payload) {
        return match(context, objectMapper.convertValue(payload, matchRequestClass()));
    }

    @Override
    public Object applyItems(RequestContext context, JsonNode payload) {
        return applyItems(context, objectMapper.convertValue(payload, applyRequestClass()));
    }

    protected List<RuleApplyItemRequest> prepareItems(
            RequestContext context,
            Instant date,
            List<RuleApplyItemRequest> itemRequests
    ) {
        return itemRequests;
    }

    public List<MATCH_RES> match(RequestContext context, MATCH_REQ request) {
        Instant date = resolveDate(context, request.getDocumentDate());

        Map<String, Object> fields = request.getFields() == null
                ? Map.of()
                : request.getFields();

        // Tu du lieu Field dong, tim trong Condition Index tu do se tim ra duoc Condition tuong ung (ID BusinessRuleCondition)
        List<Long> candidateIds = candidateService.findCandidateRuleIds(
                context.getCompanyId(),
                ruleRefType(),
                fields
        );

        // Lay ra du lieu Danh sach cac Rule ---> PriceRule, DiscountRule...
        List<H> rules = CollectionUtils.isEmpty(candidateIds)
                ? findActiveRules(context.getCompanyId(), date)
                : findActiveCandidateRules(
                context.getCompanyId(),
                candidateIds,
                date
        );

        Set<Long> ruleIds = rules.stream()
                .map(BaseRule::getId)
                .collect(Collectors.toSet());

        Map<Long, List<BusinessRuleCondition>> conditionMap =
                businessRuleConditionRepo.findActiveConditionsByRefs(
                                context.getCompanyId(),
                                ruleRefType(),
                                ruleIds
                        )
                        .stream()
                        .collect(Collectors.groupingBy(
                                BusinessRuleCondition::getRefId,
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        List<H> matchedRules = rules.stream()
                .filter(rule -> matchService.matches(
                        conditionMap.getOrDefault(rule.getId(), List.of()),
                        fields
                ))
                .sorted(ruleComparator())
                .toList();

        AtomicInteger rank = new AtomicInteger(1);

        return matchedRules.stream()
                .map(rule -> markDefaultSelected(
                        toMatchResult(rule),
                        rank.getAndIncrement()
                ))
                .toList();
    }

    public List<APPLY_RES> applyItems(RequestContext context, APPLY_REQ request) {
        Instant date = resolveDate(context, request.getDocumentDate());

        List<RuleApplyItemRequest> rawItems = request.getItems();

        if (CollectionUtils.isEmpty(rawItems)) {
            return List.of();
        }

        List<RuleApplyItemRequest> applyItems = prepareItems(context, date, rawItems);

        if (CollectionUtils.isEmpty(applyItems)) {
            applyItems = rawItems;
        }

        if (CollectionUtils.isEmpty(request.getRuleIds())) {
            return buildDefaultResults(context, date, applyItems);
        }

        // Lay danh sach cac Rule tuong ung voi RuleIds dang hoat dong, Rule: PriceRule, DiscountRule
        List<H> rules = findActiveRulesByIds(
                context.getCompanyId(),
                request.getRuleIds(),
                date
        );

        if (CollectionUtils.isEmpty(rules)) {
            return buildDefaultResults(context, date, applyItems);
        }

        // Lay danh sach cac Line theo RuleIds
        List<L> lines = findLines(
                context.getCompanyId(),
                rules.stream().map(BaseRule::getId).toList()
        );

        if (CollectionUtils.isEmpty(lines)) {
            return buildDefaultResults(context, date, applyItems);
        }

        // Map du lieu RuleLine theo RuleId
        Map<Long, List<L>> lineMap = lines.stream()
                .collect(Collectors.groupingBy(
                        this::getRuleId,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        lineMap.replaceAll((ruleId, ruleLines) ->
                ruleLines.stream()
                        .sorted(lineComparator())
                        .toList()
        );

        List<Long> lineIds = lines.stream()
                .map(BaseRuleLine::getId)
                .toList();

        // Lay du lieu va Map RuleLineTier (Dieu kien bac thang) theo lineIds, key: lineId, value: List<RuleLineTierDTO>
        Map<Long, List<RuleLineTierDTO>> tierMap =
                ruleLineTierService.getByRefs(
                        context,
                        lineRefType(),
                        lineIds
                );
        tierMap.replaceAll((lineId, tiers) ->
                tiers.stream()
                        .sorted(tierComparator())
                        .toList()
        );

        return applyItems
                .stream()
                .map(itemRequest -> applyOneItem(
                        context, date, itemRequest,
                        rules, lineMap, tierMap
                ))
                .toList();
    }

    protected APPLY_RES applyOneItem(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest itemRequest,
            List<H> rules,
            Map<Long, List<L>> lineMap,
            Map<Long, List<RuleLineTierDTO>> tierMap
    ) {
        for (H rule : rules) {
            Optional<L> matchedLine = lineMap
                    .getOrDefault(rule.getId(), List.of())
                    .stream()
                    .filter(line -> matchRuleLine(line, itemRequest))
                    .findFirst();

            if (matchedLine.isEmpty()) {
                continue;
            }

            L line = matchedLine.get();

            RuleLineTierDTO tier = findMatchedTierInMemory(
                    line,
                    tierMap.getOrDefault(line.getId(), List.of()),
                    itemRequest
            ).orElse(null);

            return applyMatchedLine(context, date, itemRequest, rule, line, tier);
        }

        return buildDefaultResult(context, date, itemRequest);
    }

    protected boolean matchRuleLine(L line, RuleApplyItemRequest itemRequest) {
        return helper.matchTarget(
                line.getApplyType(),
                line.getItemPriceId(),
                line.getItemId(),
                line.getItemCode(),
                line.getItemGroupCode(),
                itemRequest
        );
    }

    protected Optional<RuleLineTierDTO> findMatchedTierInMemory(
            L line,
            List<RuleLineTierDTO> tiers,
            RuleApplyItemRequest itemRequest
    ) {
        String conditionType = getTransactionConditionType(line);

        BigDecimal actualValue = ConditionConstants.AMOUNT.equals(conditionType)
                ? itemRequest.getAmount()
                : itemRequest.getQuantity();

        return findByConditionType(
                tiers,
                conditionType,
                actualValue
        );
    }

    private Optional<RuleLineTierDTO> findByConditionType(
            List<RuleLineTierDTO> tiers,
            String conditionType,
            BigDecimal actualValue
    ) {
        if (actualValue == null || CollectionUtils.isEmpty(tiers)) {
            return Optional.empty();
        }

        return tiers.stream()
                .filter(tier -> conditionType.equals(tier.getConditionType()))
                .filter(tier -> tier.getFromValue() != null)
                .filter(tier -> tier.getFromValue().compareTo(actualValue) <= 0)
                .filter(tier -> tier.getToValue() == null
                        || tier.getToValue().compareTo(actualValue) >= 0)
                .min(tierComparator());
    }

    protected String getTransactionConditionType(L line) {
        if (line.getTransactionConditionType() == null
                || line.getTransactionConditionType().isBlank()) {
            return ConditionConstants.QUANTITY;
        }

        return line.getTransactionConditionType();
    }

    protected List<APPLY_RES> buildDefaultResults(
            RequestContext context,
            Instant date,
            List<RuleApplyItemRequest> itemRequests
    ) {
        return itemRequests.stream()
                .map(itemRequest -> buildDefaultResult(context, date, itemRequest))
                .toList();
    }

    protected MATCH_RES markDefaultSelected(
            MATCH_RES response,
            int rank
    ) {
        return response;
    }

    protected Comparator<H> ruleComparator() {
        return Comparator
                .comparing(
                        (H rule) -> rule.getLevel(),
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRule::getPriority,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRule::getFromDate,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRule::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Comparator<L> lineComparator() {
        return Comparator
                .comparing(
                        (L line) -> helper.applyTypePriority(line.getApplyType())
                )
                .reversed()
                .thenComparing(
                        BaseRuleLine::getPriority,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRuleLine::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Comparator<RuleLineTierDTO> tierComparator() {
        return Comparator
                .comparing(
                        RuleLineTierDTO::getPriority,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
                .thenComparing(
                        RuleLineTierDTO::getFromValue,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
                .thenComparing(
                        RuleLineTierDTO::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Instant resolveDate(
            RequestContext context,
            Instant date
    ) {
        return date == null ? context.getRequestTime() : date;
    }

}