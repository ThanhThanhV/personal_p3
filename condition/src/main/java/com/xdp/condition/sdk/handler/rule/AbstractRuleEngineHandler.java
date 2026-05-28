package com.xdp.condition.sdk.handler.rule;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.request.BaseRuleApplyItemsRequest;
import com.xdp.condition.sdk.dto.request.BaseRuleMatchRequest;
import com.xdp.condition.sdk.dto.request.RuleApplyItemRequest;
import com.xdp.condition.sdk.model.BaseRule;
import com.xdp.condition.sdk.model.BaseRuleItem;
import com.xdp.condition.sdk.service.BusinessRuleMatchService;
import com.xdp.condition.sdk.service.RuleCandidateService;
import com.xdp.condition.sdk.service.RuleItemTransactionConditionService;
import com.xdp.condition.sdk.utils.RuleApplyHelper;
import com.xdp.lib.dto.RequestContext;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.collections.CollectionUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class AbstractRuleEngineHandler<
        R extends BaseRule,
        I extends BaseRuleItem,
        MATCH_REQ extends BaseRuleMatchRequest,
        APPLY_REQ extends BaseRuleApplyItemsRequest,
        MATCH_RES,
        APPLY_RES
        > implements RuleEngineHandler {

    final ObjectMapper objectMapper;
    final RuleCandidateService candidateService;
    final BusinessRuleMatchService matchService;
    final RuleItemTransactionConditionService transactionConditionService;
    final RuleApplyHelper helper;

    protected abstract Class<MATCH_REQ> matchRequestClass();

    protected abstract Class<APPLY_REQ> applyRequestClass();

    protected abstract String ruleRefType();

    protected abstract String itemRefType();

    protected abstract List<R> findActiveRules(Long cid, Instant date);

    protected abstract List<R> findActiveCandidateRules(
            Long cid,
            Collection<Long> ids,
            Instant date
    );

    protected abstract List<R> findActiveRulesByIds(
            Long cid,
            Collection<Long> ids,
            Instant date
    );

    protected abstract List<I> findItems(
            Long cid,
            Collection<Long> ruleIds
    );

    protected abstract Long getRuleId(I item);

    protected abstract MATCH_RES toMatchResult(R rule);

    protected abstract APPLY_RES applyMatchedItem(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest requestItem,
            R rule,
            I ruleItem,
            RuleItemTransactionConditionDTO condition
    );

    protected abstract APPLY_RES buildDefaultResult(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest item
    );

    protected MATCH_REQ parseMatch(JsonNode payload) {
        return objectMapper.convertValue(payload, matchRequestClass());
    }

    protected APPLY_REQ parseApply(JsonNode payload) {
        return objectMapper.convertValue(payload, applyRequestClass());
    }

    @Override
    public Object match(RequestContext context, JsonNode payload) {
        return match(context, parseMatch(payload));
    }

    @Override
    public Object applyItems(RequestContext context, JsonNode payload) {
        return applyItems(context, parseApply(payload));
    }

    public List<MATCH_RES> match(
            RequestContext context,
            MATCH_REQ request
    ) {
        Instant date = resolveDate(context, request.getDocumentDate());

        Map<String, Object> fields = request.getFields() == null
                ? Map.of()
                : request.getFields();

        List<Long> candidateIds = candidateService.findCandidateRuleIds(
                context.getCompanyId(),
                ruleRefType(),
                fields
        );

        List<R> rules = CollectionUtils.isEmpty(candidateIds)
                ? findActiveRules(context.getCompanyId(), date)
                : findActiveCandidateRules(
                context.getCompanyId(),
                candidateIds,
                date
        );

        return rules.stream()
                .filter(rule -> matchService.matches(
                        context.getCompanyId(),
                        ruleRefType(),
                        rule.getId(),
                        fields
                ))
                .sorted(ruleComparator())
                .map(this::toMatchResult)
                .toList();
    }

    public List<APPLY_RES> applyItems(
            RequestContext context,
            APPLY_REQ request
    ) {
        Instant date = resolveDate(context, request.getDocumentDate());

        if (CollectionUtils.isEmpty(request.getItems())) {
            return List.of();
        }

        List<R> rules = CollectionUtils.isEmpty(request.getRuleIds())
                ? List.of()
                : findActiveRulesByIds(
                context.getCompanyId(),
                request.getRuleIds(),
                date
        );

        if (CollectionUtils.isEmpty(rules)) {
            return buildDefaultResults(context, date, request.getItems());
        }

        List<I> ruleItems = findItems(
                context.getCompanyId(),
                rules.stream().map(BaseRule::getId).toList()
        );

        Map<Long, List<I>> itemMap = ruleItems.stream()
                .collect(Collectors.groupingBy(
                        this::getRuleId,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        Map<Long, List<RuleItemTransactionConditionDTO>> conditionMap =
                transactionConditionService.getByRefs(
                        context,
                        itemRefType(),
                        ruleItems.stream().map(BaseRuleItem::getId).toList()
                );

        return request.getItems()
                .stream()
                .map(item -> applyOneItem(
                        context,
                        date,
                        item,
                        rules,
                        itemMap,
                        conditionMap
                ))
                .toList();
    }

    List<R> loadRulesForApply(
            RequestContext context,
            APPLY_REQ request,
            Instant date
    ) {
        if (CollectionUtils.isEmpty(request.getRuleIds())) {
            return List.of();
        }

        return findActiveRulesByIds(
                context.getCompanyId(),
                request.getRuleIds(),
                date
        );
    }

    APPLY_RES applyOneItem(
            RequestContext context,
            Instant date,
            RuleApplyItemRequest requestItem,
            List<R> rules,
            Map<Long, List<I>> itemMap,
            Map<Long, List<RuleItemTransactionConditionDTO>> conditionMap
    ) {
        for (R rule : rules) {
            Optional<I> matchedItem = itemMap
                    .getOrDefault(rule.getId(), List.of())
                    .stream()
                    .filter(ruleItem -> matchRuleItem(ruleItem, requestItem))
                    .min(ruleItemComparator());

            if (matchedItem.isEmpty()) {
                continue;
            }

            I ruleItem = matchedItem.get();

            Optional<RuleItemTransactionConditionDTO> condition =
                    findMatchedTransactionConditionInMemory(
                            conditionMap.getOrDefault(
                                    ruleItem.getId(),
                                    List.of()
                            ),
                            requestItem
                    );

            return applyMatchedItem(
                    context,
                    date,
                    requestItem,
                    rule,
                    ruleItem,
                    condition.orElse(null)
            );
        }

        return buildDefaultResult(
                context,
                date,
                requestItem
        );
    }

    List<APPLY_RES> buildDefaultResults(
            RequestContext context,
            Instant date,
            List<RuleApplyItemRequest> items
    ) {
        return items.stream()
                .map(item -> buildDefaultResult(
                        context,
                        date,
                        item
                ))
                .toList();
    }

    boolean matchRuleItem(
            I ruleItem,
            RuleApplyItemRequest requestItem
    ) {
        return helper.matchTarget(
                ruleItem.getApplyType(),
                ruleItem.getItemGroup(),
                ruleItem.getItemPriceId(),
                requestItem
        );
    }

    protected Optional<RuleItemTransactionConditionDTO> findMatchedTransactionConditionInMemory(
            List<RuleItemTransactionConditionDTO> conditions,
            RuleApplyItemRequest item
    ) {
        Optional<RuleItemTransactionConditionDTO> amountCondition =
                findByConditionType(
                        conditions,
                        "amount",
                        item.getAmount()
                );

        if (amountCondition.isPresent()) {
            return amountCondition;
        }

        return findByConditionType(
                conditions,
                "quantity",
                item.getQuantity()
        );
    }

    private Optional<RuleItemTransactionConditionDTO> findByConditionType(
            List<RuleItemTransactionConditionDTO> conditions,
            String conditionType,
            BigDecimal actualValue
    ) {
        if (actualValue == null || CollectionUtils.isEmpty(conditions)) {
            return Optional.empty();
        }

        return conditions.stream()
                .filter(c -> conditionType.equals(c.getConditionType()))
                .filter(c -> c.getFromValue() != null)
                .filter(c -> c.getFromValue().compareTo(actualValue) <= 0)
                .filter(c -> c.getToValue() == null || c.getToValue().compareTo(actualValue) >= 0).min(transactionConditionComparator());
    }

    protected Comparator<RuleItemTransactionConditionDTO> transactionConditionComparator() {
        return Comparator
                .comparing(
                        RuleItemTransactionConditionDTO::getPriority,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        RuleItemTransactionConditionDTO::getFromValue,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        RuleItemTransactionConditionDTO::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Comparator<I> ruleItemComparator() {
        return Comparator
                .comparing(
                        (I item) -> helper.applyTypePriority(item.getApplyType())
                )
                .reversed()
                .thenComparing(
                        BaseRuleItem::getPriority,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRuleItem::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Comparator<R> ruleComparator() {
        return Comparator
                .comparing(
                        (R rule) -> rule.getLevel(),
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRule::getPriority,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
                .thenComparing(
                        BaseRule::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
    }

    protected Instant resolveDate(
            RequestContext context,
            Instant date
    ) {
        return date == null
                ? context.getRequestTime()
                : date;
    }

}