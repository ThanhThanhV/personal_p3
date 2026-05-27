package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceRuleItemDTO;
import com.xdp.condition.sdk.dto.RuleItemTransactionConditionDTO;
import com.xdp.condition.sdk.dto.import_data.PriceRuleItemImportDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.dto.import_data.base.ImportResult;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.PriceRuleItem;
import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import com.xdp.condition.sdk.repository.PriceRuleItemRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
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

        Page<PriceRuleItem> page = priceRuleItemRepo.search(
                context.getCompanyId(),
                priceRuleId,
                s.getKeyword(),
                s.getApplyType(),
                s.getItemGroup(),
                s.getItemPriceId(),
                s.getStatus(),
                pageable
        );

        List<Long> refIds = page.getContent()
                .stream()
                .map(PriceRuleItem::getId)
                .toList();

        Map<Long, List<RuleItemTransactionConditionDTO>> conditionMap =
                transactionConditionService.getByRefs(
                        context,
                        RuleConstants.REF_PRICE_RULE_ITEM,
                        refIds
                );

        return page.map(item -> PriceRuleItemDTO.of(
                item,
                conditionMap.getOrDefault(item.getId(), List.of())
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
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_item_not_found));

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
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_item_not_found));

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
    public ImportResult importItems(
            RequestContext context,
            Long priceRuleId,
            List<PriceRuleItemImportDTO> DTOs
    ) {
        validateRuleExists(context, priceRuleId);

        if (ObjectUtils.isEmpty(DTOs)) {
            return ImportResult.success(0);
        }

        ImportErrors errors = new ImportErrors();

        for (int i = 0; i < DTOs.size(); i++) {
            long rowIndex = i + 1L;
            PriceRuleItemImportDTO row = DTOs.get(i);

            validatePriceItemRow(row, rowIndex, errors);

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

        List<PriceRuleItem> items = DTOs.stream()
                .peek(dto -> dto.setPriceRuleId(priceRuleId))
                .map(PriceRuleItemImportDTO::toEntity)
                .map(entity -> PriceRuleItem.ofCreate(context, entity))
                .toList();

        List<PriceRuleItem> savedItems = priceRuleItemRepo.saveAll(items);

        List<RuleItemTransactionCondition> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            allConditions.addAll(
                    transactionConditionService.buildEntitiesNoValidate(
                            context,
                            RuleConstants.REF_PRICE_RULE_ITEM,
                            savedItems.get(i).getId(),
                            DTOs.get(i).getTransactionConditions()
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return ImportResult.success(savedItems.size());
    }

    private void validatePriceItemRow(
            PriceRuleItemImportDTO row,
            Long rowIndex,
            ImportErrors errors
    ) {
        if (row == null) {
            errors.addHeader(rowIndex, "row", ConditionConstants.ValidationCode.price_rule_item_not_blank_row);
            return;
        }

        if (ObjectUtils.isEmpty(row.getApplyType())) {
            errors.addHeader(rowIndex, "applyType", ConditionConstants.ValidationCode.price_rule_item_not_blank_apply_type);
        }

        if ("ITEM_GROUP".equals(row.getApplyType()) && ObjectUtils.isEmpty(row.getItemGroup())) {
            errors.addHeader(rowIndex, "itemGroup", ConditionConstants.ValidationCode.price_rule_item_not_blank_item_group);
        }

        if ("ITEM".equals(row.getApplyType()) && row.getItemPriceId() == null) {
            errors.addHeader(rowIndex, "itemPriceId", ConditionConstants.ValidationCode.price_rule_item_not_blank_item_price_id);
        }

        if (ObjectUtils.isEmpty(row.getPriceType())) {
            errors.addHeader(rowIndex, "priceType", ConditionConstants.ValidationCode.price_rule_item_not_blank_price_type);
        }

        if (row.getPriceValue() == null) {
            errors.addHeader(rowIndex, "priceValue", ConditionConstants.ValidationCode.price_rule_item_not_blank_price_value);
        }
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        PriceRuleItem entity = priceRuleItemRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_item_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        priceRuleItemRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long priceRuleId) {
        if (priceRuleId == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_item_not_blank_price_rule_id);
        }

        priceRuleRepo.findByCompanyIdAndId(context.getCompanyId(), priceRuleId)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_not_found));
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}