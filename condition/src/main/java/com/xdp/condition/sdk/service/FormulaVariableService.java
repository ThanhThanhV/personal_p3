package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PricingFormula;
import com.xdp.condition.sdk.model.PricingFormulaVariable;
import com.xdp.condition.sdk.repository.FormulaVariableRepo;
import com.xdp.condition.sdk.repository.PriceDataSourceFieldRepo;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.FormulaHistoryUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FormulaVariableService {

    @Autowired
    private FormulaVariableRepo repo;

    @Autowired
    private FormulaService formulaService;

    @Autowired
    private FormulaHistoryUtils historyUtils;

    @Autowired
    private PriceDataSourceRepo dataSourceRepo;

    @Autowired
    private PriceDataSourceFieldRepo dataSourceFieldRepo;

    @Transactional(readOnly = true)
    public List<PricingFormulaVariableDTO> list(RequestContext context, String formulaCode) {
        formulaService.findEntityByCode(context, formulaCode);
        return repo.findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(context.getCompanyId(), formulaCode)
                   .stream()
                   .map(PricingFormulaVariableDTO::fromEntity)
                   .toList();
    }

    @Transactional
    public PricingFormulaVariableDTO create(RequestContext context, String formulaCode, PricingFormulaVariableDTO dto) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        validate(context, formulaCode, -1L, dto);
        PricingFormulaVariable entity = PricingFormulaVariable.of(context, formulaCode, dto);
        repo.save(entity);
        historyUtils.write(context,
                formula.getId(),
                dto.getVariableCode(),
                ConditionConstants.FormulaHistoryObjectType.VARIABLE,
                ConditionConstants.FormulaHistoryAction.ADD_VARIABLE,
                "Thêm biến: " + dto.getVariableCode());
        return PricingFormulaVariableDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaVariableDTO update(RequestContext context, String formulaCode, Long varId, PricingFormulaVariableDTO dto) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVariable entity = findVariable(context, varId, formulaCode);
        validate(context, formulaCode, varId, dto);
        entity.update(context, dto);
        repo.save(entity);
        historyUtils.write(context,
                formula.getId(),
                entity.getVariableCode(),
                ConditionConstants.FormulaHistoryObjectType.VARIABLE,
                ConditionConstants.FormulaHistoryAction.UPDATE_VARIABLE,
                "Cập nhật biến: " + entity.getVariableCode());
        return PricingFormulaVariableDTO.fromEntity(entity);
    }

    @Transactional
    public void delete(RequestContext context, String formulaCode, Long varId) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVariable entity = findVariable(context, varId, formulaCode);
        String deletedCode = entity.getVariableCode();
        repo.delete(entity);
        historyUtils.write(context,
                formula.getId(),
                deletedCode,
                ConditionConstants.FormulaHistoryObjectType.VARIABLE,
                ConditionConstants.FormulaHistoryAction.DELETE_VARIABLE,
                "Xóa biến: " + deletedCode);
    }

    // -------------------------------------------------------------------------

    private PricingFormulaVariable findVariable(RequestContext context, Long varId, String formulaCode) {
        PricingFormulaVariable entity = repo.findByCompanyIdAndId(context.getCompanyId(), varId)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.formula_variable_not_found));
        if (!formulaCode.equals(entity.getFormulaCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_not_found);
        }
        return entity;
    }

    private void validate(RequestContext context, String formulaCode, Long currentId, PricingFormulaVariableDTO dto) {
        if (StringUtils.isBlank(dto.getVariableCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_code_blank);
        }
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), formulaCode, dto.getVariableCode(), currentId))) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_code_exists);
        }
        if (ConditionConstants.VariableType.DATA_SOURCE.name().equals(dto.getVariableType())) {
            validateSourceAndField(context, dto.getSourceCode(), dto.getValueField());
        } else if (ConditionConstants.VariableType.CONSTANT.name().equals(dto.getVariableType())) {
            if (StringUtils.isBlank(dto.getConstantValue())) {
                throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_constant_value_blank);
            }
        }
    }

    private void validateSourceAndField(RequestContext context, String sourceCode, String valueField) {
        PriceDataSource source = dataSourceRepo.findByCompanyIdAndSourceCode(context.getCompanyId(), sourceCode)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.formula_variable_source_not_found));

        var field = dataSourceFieldRepo.findByPriceDataSourceIdAndFieldKey(source.getId(), valueField)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.formula_variable_value_field_not_found));

        if (!Boolean.TRUE.equals(field.getIsFormula())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_value_field_not_formula);
        }
    }
}
