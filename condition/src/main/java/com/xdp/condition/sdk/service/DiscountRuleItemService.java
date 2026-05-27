package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.DiscountRuleItemDTO;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.import_data.DiscountRuleItemImportDTO;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.DiscountRuleItem;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.DiscountRuleItemRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DiscountRuleItemService {

    final DiscountRuleRepo discountRuleRepo;
    final DiscountRuleItemRepo discountRuleItemRepo;
    final RuleItemTransactionConditionService transactionConditionService;

    @Transactional(readOnly = true)
    public Page<DiscountRuleItemDTO> search(
            RequestContext context,
            Long discountRuleId,
            RuleItemSearch search,
            Pageable pageable
    ) {
        validateRuleExists(context, discountRuleId);

        RuleItemSearch s = search == null ? new RuleItemSearch() : search;

        return discountRuleItemRepo.search(
                        context.getCompanyId(),
                        discountRuleId,
                        normalizeKeyword(s.getKeyword()),
                        blankToNull(s.getApplyType()),
                        blankToNull(s.getItemGroup()),
                        s.getItemPriceId(),
                        s.getStatus() == null ? RuleConstants.ACTIVE : s.getStatus(),
                        pageable
                )
                .map(item -> DiscountRuleItemDTO.of(
                        item,
                        transactionConditionService.getByRef(
                                context,
                                RuleConstants.REF_DISCOUNT_RULE_ITEM,
                                item.getId()
                        )
                ));
    }

    @Transactional
    public DiscountRuleItemDTO create(RequestContext context, DiscountRuleItemDTO request) {
        validateRuleExists(context, request.getDiscountRuleId());

        DiscountRuleItem item = DiscountRuleItem.ofCreate(context, request.toEntity());
        item = discountRuleItemRepo.save(item);

        transactionConditionService.rebuild(
                context,
                RuleConstants.REF_DISCOUNT_RULE_ITEM,
                item.getId(),
                request.getTransactionConditions()
        );

        return get(context, item.getId());
    }

    @Transactional
    public DiscountRuleItemDTO update(RequestContext context, Long id, DiscountRuleItemDTO request) {
        DiscountRuleItem entity = discountRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("discount_rule_item_not_found"));

        request.setDiscountRuleId(entity.getDiscountRuleId());

        entity.ofUpdate(context, request.toEntity());
        entity = discountRuleItemRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                RuleConstants.REF_DISCOUNT_RULE_ITEM,
                entity.getId(),
                request.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public DiscountRuleItemDTO get(RequestContext context, Long id) {
        DiscountRuleItem item = discountRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("discount_rule_item_not_found"));

        return DiscountRuleItemDTO.of(
                item,
                transactionConditionService.getByRef(
                        context,
                        RuleConstants.REF_DISCOUNT_RULE_ITEM,
                        item.getId()
                )
        );
    }

    @Transactional
    public List<DiscountRuleItemDTO> importItems(
            RequestContext context,
            Long discountRuleId,
            List<DiscountRuleItemImportDTO> requests
    ) {
        validateRuleExists(context, discountRuleId);

        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<DiscountRuleItem> items = requests.stream()
                .peek(dto -> dto.setDiscountRuleId(discountRuleId))
                .map(DiscountRuleItemImportDTO::toEntity)
                .map(entity -> DiscountRuleItem.ofCreate(context, entity))
                .toList();

        List<DiscountRuleItem> savedItems = discountRuleItemRepo.saveAll(items);

        List<RuleItemTransactionCondition> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            DiscountRuleItem savedItem = savedItems.get(i);
            DiscountRuleItemImportDTO sourceDto = requests.get(i);

            List<RuleItemTransactionConditionDTO> conditions = sourceDto.getTransactionConditions();
            if (conditions == null || conditions.isEmpty()) {
                continue;
            }

            allConditions.addAll(
                    transactionConditionService.buildEntities(
                            context,
                            RuleConstants.REF_DISCOUNT_RULE_ITEM,
                            savedItem.getId(),
                            conditions
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return savedItems.stream()
                .map(item -> DiscountRuleItemDTO.of(item, List.of()))
                .toList();
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DiscountRuleItem entity = discountRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException("discount_rule_item_not_found"));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        discountRuleItemRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long discountRuleId) {
        if (discountRuleId == null) {
            throw new BusinessException("discount_rule_id_required");
        }

        discountRuleRepo.findByCompanyIdAndId(context.getCompanyId(), discountRuleId)
                .orElseThrow(() -> new BusinessException("discount_rule_not_found"));
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}