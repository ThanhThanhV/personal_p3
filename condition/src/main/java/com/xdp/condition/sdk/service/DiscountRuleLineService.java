package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.DiscountRuleLineDTO;
import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.import_data.DiscountRuleLineImportDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.dto.import_data.base.ImportResult;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.DiscountRuleLine;
import com.xdp.condition.sdk.model.RuleLineTier;
import com.xdp.condition.sdk.repository.DiscountRuleLineRepo;
import com.xdp.condition.sdk.repository.DiscountRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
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
public class DiscountRuleLineService {

    final DiscountRuleRepo discountRuleRepo;
    final DiscountRuleLineRepo discountRuleLineRepo;
    final RuleLineTierService transactionConditionService;

    @Transactional(readOnly = true)
    public Page<DiscountRuleLineDTO> search(
            RequestContext context,
            Long discountRuleId,
            RuleItemSearch search,
            Pageable pageable
    ) {
        validateRuleExists(context, discountRuleId);

        RuleItemSearch s = search == null ? new RuleItemSearch() : search;

        Page<DiscountRuleLine> page = discountRuleLineRepo.search(
                context.getCompanyId(),
                discountRuleId,
                s.getKeyword(),
                s.getApplyType(),
                s.getItemGroup(),
                s.getStatus(),
                pageable
        );

        List<Long> itemIds = page.getContent()
                .stream()
                .map(DiscountRuleLine::getId)
                .toList();

        Map<Long, List<RuleLineTierDTO>> conditionMap =
                transactionConditionService.getByRefs(
                        context,
                        ConditionConstants.REF_DISCOUNT_RULE_LINE,
                        itemIds
                );

        return page.map(item -> DiscountRuleLineDTO.of(
                item,
                conditionMap.getOrDefault(item.getId(), List.of())
        ));
    }

    @Transactional
    public DiscountRuleLineDTO create(RequestContext context, DiscountRuleLineDTO dto) {
        validateRuleExists(context, dto.getDiscountRuleId());

        DiscountRuleLine entity = DiscountRuleLine.ofCreate(context, dto.toEntity());
        entity = discountRuleLineRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                ConditionConstants.REF_DISCOUNT_RULE_LINE,
                entity.getId(),
                entity,
                dto.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional
    public DiscountRuleLineDTO update(RequestContext context, Long id, DiscountRuleLineDTO dto) {
        DiscountRuleLine entity = discountRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_not_found));

        dto.setDiscountRuleId(entity.getDiscountRuleId());

        entity.ofUpdate(context, dto.toEntity());
        entity = discountRuleLineRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                ConditionConstants.REF_DISCOUNT_RULE_LINE,
                entity.getId(),
                entity,
                dto.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public DiscountRuleLineDTO get(RequestContext context, Long id) {
        DiscountRuleLine item = discountRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_not_found));

        return DiscountRuleLineDTO.of(
                item,
                transactionConditionService.getByRef(
                        context,
                        ConditionConstants.REF_DISCOUNT_RULE_LINE,
                        item.getId()
                )
        );
    }

    @Transactional
    public ImportResult importItems(
            RequestContext context,
            Long discountRuleId,
            List<DiscountRuleLineImportDTO> DTOs
    ) {
        validateRuleExists(context, discountRuleId);

        if (ObjectUtils.isEmpty(DTOs)) {
            return ImportResult.success(0);
        }

        ImportErrors errors = new ImportErrors();

        for (int i = 0; i < DTOs.size(); i++) {
            long rowIndex = i + 1L;
            DiscountRuleLineImportDTO row = DTOs.get(i);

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

        List<DiscountRuleLine> items = DTOs.stream()
                .peek(dto -> dto.setDiscountRuleId(discountRuleId))
                .map(DiscountRuleLineImportDTO::toEntity)
                .map(entity -> DiscountRuleLine.ofCreate(context, entity))
                .toList();

        List<DiscountRuleLine> savedItems = discountRuleLineRepo.saveAll(items);

        List<RuleLineTier> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            allConditions.addAll(
                    transactionConditionService.buildEntitiesNoValidate(
                            context,
                            ConditionConstants.REF_DISCOUNT_RULE_LINE,
                            savedItems.get(i).getId(),
                            savedItems.get(i),
                            DTOs.get(i).getTransactionConditions()
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return ImportResult.success(savedItems.size());
    }

    private void validateDiscountItemRow(
            DiscountRuleLineImportDTO row,
            Long rowIndex,
            ImportErrors errors
    ) {
        if (row == null) {
            errors.addHeader(rowIndex, "row", ConditionConstants.ValidationCode.discount_rule_line_not_blank_row);
            return;
        }

        if (ObjectUtils.isEmpty(row.getApplyType())) {
            errors.addHeader(rowIndex, "applyType", ConditionConstants.ValidationCode.discount_rule_line_not_blank_apply_type);
        }

        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(row.getApplyType()) && ObjectUtils.isEmpty(row.getItemGroupCode())) {
            errors.addHeader(rowIndex, "itemGroupCode", ConditionConstants.ValidationCode.discount_rule_line_not_blank_item_group_code);
        }

        if (ConditionConstants.APPLY_TYPE_ITEM.equals(row.getApplyType()) && row.getItemId() == null) {
            errors.addHeader(rowIndex, "itemId", ConditionConstants.ValidationCode.discount_rule_line_not_blank_item_id);
        }

        if (ObjectUtils.isEmpty(row.getDiscountType())) {
            errors.addHeader(rowIndex, "discountType", ConditionConstants.ValidationCode.discount_rule_line_not_blank_discount_type);
        }

        if (row.getDiscountValue() == null) {
            errors.addHeader(rowIndex, "discountValue", ConditionConstants.ValidationCode.discount_rule_line_not_blank_discount_value);
        }
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        DiscountRuleLine entity = discountRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        discountRuleLineRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long discountRuleId) {
        if (discountRuleId == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.discount_rule_line_not_blank_discount_rule_id);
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