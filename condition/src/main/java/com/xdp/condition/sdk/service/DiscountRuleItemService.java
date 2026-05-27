package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.DiscountRuleItemDTO;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.import_data.DiscountRuleItemImportDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.dto.import_data.base.ImportResult;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.DiscountRuleItem;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.DiscountRuleItemRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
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
import java.util.Map;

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

        Page<DiscountRuleItem> page = discountRuleItemRepo.search(
                context.getCompanyId(),
                discountRuleId,
                s.getKeyword(),
                s.getApplyType(),
                s.getItemGroup(),
                s.getItemPriceId(),
                s.getStatus(),
                pageable
        );

        List<Long> itemIds = page.getContent()
                .stream()
                .map(DiscountRuleItem::getId)
                .toList();

        Map<Long, List<RuleItemTransactionConditionDTO>> conditionMap =
                transactionConditionService.getByRefs(
                        context,
                        RuleConstants.REF_DISCOUNT_RULE_ITEM,
                        itemIds
                );

        return page.map(item -> DiscountRuleItemDTO.of(
                item,
                conditionMap.getOrDefault(item.getId(), List.of())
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
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_item_not_found));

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
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_item_not_found));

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
    public ImportResult importItems(
            RequestContext context,
            Long discountRuleId,
            List<DiscountRuleItemImportDTO> DTOs
    ) {
        validateRuleExists(context, discountRuleId);

        if (ObjectUtils.isEmpty(DTOs)) {
            return ImportResult.success(0);
        }

        ImportErrors errors = new ImportErrors();

        for (int i = 0; i < DTOs.size(); i++) {
            long rowIndex = i + 1L;
            DiscountRuleItemImportDTO row = DTOs.get(i);

            validateDiscountItemRow(row, rowIndex, errors);

            if (row != null) {
                transactionConditionService.validateRows(
                        row.getTransactionConditions(),
                        rowIndex,
                        errors
                );
            }
        }

        if (errors.hasError()) {
            return ImportResult.errors(0, DTOs.size(), errors);
        }

        List<DiscountRuleItem> items = DTOs.stream()
                .peek(dto -> dto.setDiscountRuleId(discountRuleId))
                .map(DiscountRuleItemImportDTO::toEntity)
                .map(entity -> DiscountRuleItem.ofCreate(context, entity))
                .toList();

        List<DiscountRuleItem> savedItems = discountRuleItemRepo.saveAll(items);

        List<RuleItemTransactionCondition> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            allConditions.addAll(
                    transactionConditionService.buildEntitiesNoValidate(
                            context,
                            RuleConstants.REF_DISCOUNT_RULE_ITEM,
                            savedItems.get(i).getId(),
                            DTOs.get(i).getTransactionConditions()
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return ImportResult.success(savedItems.size());
    }

    private void validateDiscountItemRow(
            DiscountRuleItemImportDTO row,
            Long rowIndex,
            ImportErrors errors
    ) {
        if (row == null) {
            errors.addHeader(rowIndex, "row", ConditionConstants.ValidationCode.discount_rule_item_not_blank_row);
            return;
        }

        if (ObjectUtils.isEmpty(row.getApplyType())) {
            errors.addHeader(rowIndex, "applyType", ConditionConstants.ValidationCode.discount_rule_item_not_blank_apply_type);
        }

        if ("ITEM_GROUP".equals(row.getApplyType()) && ObjectUtils.isEmpty(row.getItemGroup())) {
            errors.addHeader(rowIndex, "itemGroup", ConditionConstants.ValidationCode.discount_rule_item_not_blank_item_group);
        }

        if ("ITEM".equals(row.getApplyType()) && row.getItemPriceId() == null) {
            errors.addHeader(rowIndex, "itemPriceId", ConditionConstants.ValidationCode.discount_rule_item_not_blank_item_price_id);
        }

        if (ObjectUtils.isEmpty(row.getDiscountType())) {
            errors.addHeader(rowIndex, "discountType", ConditionConstants.ValidationCode.discount_rule_item_not_blank_discount_type);
        }

        if (row.getDiscountValue() == null) {
            errors.addHeader(rowIndex, "discountValue", ConditionConstants.ValidationCode.discount_rule_item_not_blank_discount_value);
        }
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DiscountRuleItem entity = discountRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_item_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        discountRuleItemRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long discountRuleId) {
        if (discountRuleId == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_item_not_blank_discount_rule_id);
        }

        discountRuleRepo.findByCompanyIdAndId(context.getCompanyId(), discountRuleId)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_not_found));
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}