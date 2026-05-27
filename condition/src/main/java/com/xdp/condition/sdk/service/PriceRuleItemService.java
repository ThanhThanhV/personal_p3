package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceRuleItemDTO;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.import_data.PriceRuleItemImportDTO;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.PriceRuleItem;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.PriceRuleItemRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PriceRuleItemService {

    final PriceRuleRepo priceRuleRepo;
    final PriceRuleItemRepo priceRuleItemRepo;
    final RuleItemTransactionConditionService transactionConditionService;

    @Transactional(readOnly = true)
    public Page<PriceRuleItemDTO> search(
            RequestContext context,
            Long priceRuleId,
            RuleItemSearch search,
            Pageable pageable
    ) {
        validateRuleExists(context, priceRuleId);

        RuleItemSearch s = search == null ? new RuleItemSearch() : search;

        return priceRuleItemRepo.search(
                        context.getCompanyId(),
                        priceRuleId,
                        normalizeKeyword(s.getKeyword()),
                        blankToNull(s.getApplyType()),
                        blankToNull(s.getItemGroup()),
                        s.getItemPriceId(),
                        s.getStatus() == null ? RuleConstants.ACTIVE : s.getStatus(),
                        pageable
                )
                .map(item -> PriceRuleItemDTO.of(
                        item,
                        transactionConditionService.getByRef(
                                context,
                                RuleConstants.REF_PRICE_RULE_ITEM,
                                item.getId()
                        )
                ));
    }

    @Transactional
    public PriceRuleItemDTO create(RequestContext context, PriceRuleItemDTO request) {
        validateRuleExists(context, request.getPriceRuleId());

        PriceRuleItem item = PriceRuleItem.ofCreate(context, request.toEntity());
        item = priceRuleItemRepo.save(item);

        transactionConditionService.rebuild(
                context,
                RuleConstants.REF_PRICE_RULE_ITEM,
                item.getId(),
                request.getTransactionConditions()
        );

        return get(context, item.getId());
    }

    @Transactional
    public PriceRuleItemDTO update(RequestContext context, Long id, PriceRuleItemDTO request) {
        PriceRuleItem entity = priceRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("price_rule_item_not_found"));

        request.setPriceRuleId(entity.getPriceRuleId());

        entity.ofUpdate(context, request.toEntity());
        entity = priceRuleItemRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                RuleConstants.REF_PRICE_RULE_ITEM,
                entity.getId(),
                request.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public PriceRuleItemDTO get(RequestContext context, Long id) {
        PriceRuleItem item = priceRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("price_rule_item_not_found"));

        return PriceRuleItemDTO.of(
                item,
                transactionConditionService.getByRef(
                        context,
                        RuleConstants.REF_PRICE_RULE_ITEM,
                        item.getId()
                )
        );
    }

    @Transactional
    public List<PriceRuleItemDTO> importItems(
            RequestContext context,
            Long priceRuleId,
            List<PriceRuleItemImportDTO> requests
    ) {
        validateRuleExists(context, priceRuleId);

        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<PriceRuleItem> items = requests.stream()
                .peek(dto -> dto.setPriceRuleId(priceRuleId))
                .map(PriceRuleItemImportDTO::toEntity)
                .map(entity -> PriceRuleItem.ofCreate(context, entity))
                .toList();

        List<PriceRuleItem> savedItems = priceRuleItemRepo.saveAll(items);

        List<RuleItemTransactionCondition> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            PriceRuleItem savedItem = savedItems.get(i);
            PriceRuleItemImportDTO sourceDto = requests.get(i);

            List<RuleItemTransactionConditionDTO> conditions = sourceDto.getTransactionConditions();
            if (conditions == null || conditions.isEmpty()) {
                continue;
            }

            allConditions.addAll(
                    transactionConditionService.buildEntities(
                            context,
                            RuleConstants.REF_PRICE_RULE_ITEM,
                            savedItem.getId(),
                            conditions
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return savedItems.stream()
                .map(item -> PriceRuleItemDTO.of(item, List.of()))
                .toList();
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        PriceRuleItem entity = priceRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("price_rule_item_not_found"));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        priceRuleItemRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long priceRuleId) {
        if (priceRuleId == null) {
            throw new BusinessException("price_rule_id_required");
        }

        priceRuleRepo.findByCompanyIdAndId(context.getCompanyId(), priceRuleId)
                .orElseThrow(() -> new BusinessException("price_rule_not_found"));
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}