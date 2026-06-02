package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceRuleLineDTO;
import com.xdp.condition.sdk.dto.RuleLineTierDTO;
import com.xdp.condition.sdk.dto.import_data.PriceRuleLineImportDTO;
import com.xdp.condition.sdk.dto.import_data.base.ImportErrors;
import com.xdp.condition.sdk.dto.import_data.base.ImportResult;
import com.xdp.condition.sdk.dto.search.RuleItemSearch;
import com.xdp.condition.sdk.model.PriceRuleLine;
import com.xdp.condition.sdk.model.RuleLineTier;
import com.xdp.condition.sdk.repository.PriceRuleLineRepo;
import com.xdp.condition.sdk.repository.PriceRuleRepo;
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
public class PriceRuleLineService {

    final PriceRuleRepo priceRuleRepo;
    final PriceRuleLineRepo priceRuleLineRepo;
    final RuleLineTierService transactionConditionService;

    @Transactional(readOnly = true)
    public Page<PriceRuleLineDTO> search(
            RequestContext context,
            Long priceRuleId,
            RuleItemSearch search,
            Pageable pageable
    ) {
        validateRuleExists(context, priceRuleId);

        RuleItemSearch s = search == null ? new RuleItemSearch() : search;

        Page<PriceRuleLine> page = priceRuleLineRepo.search(
                context.getCompanyId(),
                priceRuleId,
                s.getKeyword(),
                s.getApplyType(),
                s.getItemGroup(),
                s.getStatus(),
                pageable
        );

        List<Long> refIds = page.getContent()
                .stream()
                .map(PriceRuleLine::getId)
                .toList();

        Map<Long, List<RuleLineTierDTO>> conditionMap =
                transactionConditionService.getByRefs(
                        context,
                        ConditionConstants.REF_PRICE_RULE_LINE,
                        refIds
                );

        return page.map(item -> PriceRuleLineDTO.of(
                item,
                conditionMap.getOrDefault(item.getId(), List.of())
        ));
    }

    @Transactional
    public PriceRuleLineDTO create(RequestContext context, PriceRuleLineDTO dto) {
        validateRuleExists(context, dto.getPriceRuleId());

        PriceRuleLine entity = PriceRuleLine.ofCreate(context, dto.toEntity());
        entity = priceRuleLineRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                ConditionConstants.REF_PRICE_RULE_LINE,
                entity.getId(),
                entity,
                dto.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional
    public PriceRuleLineDTO update(RequestContext context, Long id, PriceRuleLineDTO dto) {
        PriceRuleLine entity = priceRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_line_not_found));

        dto.setPriceRuleId(entity.getPriceRuleId());

        entity.ofUpdate(context, dto.toEntity());
        entity = priceRuleLineRepo.save(entity);

        transactionConditionService.rebuild(
                context,
                ConditionConstants.REF_PRICE_RULE_LINE,
                entity.getId(),
                entity,
                dto.getTransactionConditions()
        );

        return get(context, entity.getId());
    }

    @Transactional(readOnly = true)
    public PriceRuleLineDTO get(RequestContext context, Long id) {
        PriceRuleLine item = priceRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_line_not_found));

        return PriceRuleLineDTO.of(
                item,
                transactionConditionService.getByRef(
                        context,
                        ConditionConstants.REF_PRICE_RULE_LINE,
                        item.getId()
                )
        );
    }

    @Transactional
    public ImportResult importItems(
            RequestContext context,
            Long priceRuleId,
            List<PriceRuleLineImportDTO> DTOs
    ) {
        validateRuleExists(context, priceRuleId);

        if (ObjectUtils.isEmpty(DTOs)) {
            return ImportResult.success(0);
        }

        ImportErrors errors = new ImportErrors();

        for (int i = 0; i < DTOs.size(); i++) {
            long rowIndex = i + 1L;
            PriceRuleLineImportDTO row = DTOs.get(i);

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

        List<PriceRuleLine> items = DTOs.stream()
                .peek(dto -> dto.setPriceRuleId(priceRuleId))
                .map(PriceRuleLineImportDTO::toEntity)
                .map(entity -> PriceRuleLine.ofCreate(context, entity))
                .toList();

        List<PriceRuleLine> savedItems = priceRuleLineRepo.saveAll(items);

        List<RuleLineTier> allConditions = new ArrayList<>();

        for (int i = 0; i < savedItems.size(); i++) {
            allConditions.addAll(
                    transactionConditionService.buildEntitiesNoValidate(
                            context,
                            ConditionConstants.REF_PRICE_RULE_LINE,
                            savedItems.get(i).getId(),
                            savedItems.get(i),
                            DTOs.get(i).getTransactionConditions()
                    )
            );
        }

        transactionConditionService.saveAllBuilt(allConditions);

        return ImportResult.success(savedItems.size());
    }

    private void validatePriceItemRow(
            PriceRuleLineImportDTO row,
            Long rowIndex,
            ImportErrors errors
    ) {
        if (row == null) {
            errors.addHeader(rowIndex, "row", ConditionConstants.ValidationCode.price_rule_line_not_blank_row);
            return;
        }

        if (ObjectUtils.isEmpty(row.getApplyType())) {
            errors.addHeader(rowIndex, "applyType", ConditionConstants.ValidationCode.price_rule_line_not_blank_apply_type);
        }

        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(row.getApplyType()) && ObjectUtils.isEmpty(row.getItemGroupCode())) {
            errors.addHeader(rowIndex, "itemGroupCode", ConditionConstants.ValidationCode.price_rule_line_not_blank_item_group_code);
        }

        if (ConditionConstants.APPLY_TYPE_ITEM.equals(row.getApplyType()) && row.getItemId() == null) {
            errors.addHeader(rowIndex, "itemId", ConditionConstants.ValidationCode.price_rule_line_not_blank_item_id);
        }

        if (ObjectUtils.isEmpty(row.getPriceType())) {
            errors.addHeader(rowIndex, "priceType", ConditionConstants.ValidationCode.price_rule_line_not_blank_price_type);
        }

        if (row.getPriceValue() == null) {
            errors.addHeader(rowIndex, "priceValue", ConditionConstants.ValidationCode.price_rule_line_not_blank_price_value);
        }
    }

    @Transactional
    public void delete(RequestContext context, Long id) {
        PriceRuleLine entity = priceRuleLineRepo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.price_rule_line_not_found));

        entity.setStatus(0);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(context.getRequestTime());

        priceRuleLineRepo.save(entity);
    }

    private void validateRuleExists(RequestContext context, Long priceRuleId) {
        if (priceRuleId == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_rule_line_not_blank_price_rule_id);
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