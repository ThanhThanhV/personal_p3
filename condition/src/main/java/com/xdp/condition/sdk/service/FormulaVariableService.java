package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricingFormulaVariableDTO;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PriceDataSourceField;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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

    /**
     * Lấy danh sách field chung giữa các nguồn dữ liệu được tham chiếu trong formula.
     */
    @Transactional(readOnly = true)
    public List<PriceDataSourceField> commonDataSourceFields(RequestContext context, String formulaCode) {
        formulaService.findEntityByCode(context, formulaCode);

        // Mã các nguồn dữ liệu được tham chiếu bởi biến DATA_SOURCE (distinct, giữ thứ tự tạo)
        List<String> sourceCodes = repo.findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(context.getCompanyId(), formulaCode)
                .stream()
                .filter(v -> ConditionConstants.VariableType.DATA_SOURCE.name().equals(v.getVariableType()))
                .map(PricingFormulaVariable::getSourceCode)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();

        if (sourceCodes.isEmpty()) {
            return List.of();
        }

        // Danh sách field (đang hoạt động) của từng nguồn
        List<List<PriceDataSourceField>> fieldsPerSource = new ArrayList<>();
        for (String sourceCode : sourceCodes) {
            dataSourceRepo.findByCompanyIdAndSourceCode(context.getCompanyId(), sourceCode)
                    .ifPresent(src -> fieldsPerSource.add(
                            dataSourceFieldRepo.findByCompanyIdAndPriceDataSourceId(context.getCompanyId(), src.getId())
                                    .stream()
                                    .filter(f -> f.getStatus() == null || f.getStatus() == ConditionConstants.ACTIVE)
                                    .toList()));
        }

        if (fieldsPerSource.isEmpty()) {
            return List.of();
        }

        // Giao của fieldKey trên tất cả các nguồn (giữ thứ tự theo nguồn đầu tiên)
        Set<String> commonKeys = fieldsPerSource.get(0).stream()
                .map(PriceDataSourceField::getFieldKey)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        for (int i = 1; i < fieldsPerSource.size(); i++) {
            Set<String> keys = fieldsPerSource.get(i).stream()
                    .map(PriceDataSourceField::getFieldKey)
                    .collect(Collectors.toSet());
            commonKeys.retainAll(keys);
        }

        // Trả về field đại diện (metadata lấy từ nguồn đầu tiên), không trùng key
        Map<String, PriceDataSourceField> repByKey = new LinkedHashMap<>();
        for (PriceDataSourceField f : fieldsPerSource.get(0)) {
            if (commonKeys.contains(f.getFieldKey())) {
                repByKey.putIfAbsent(f.getFieldKey(), f);
            }
        }
        return new ArrayList<>(repByKey.values());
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
                "Thêm biến: " + dto.getVariableCode(),
                FormulaHistoryUtils.diff(Map.of(), variableFields(entity)));
        return PricingFormulaVariableDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaVariableDTO update(RequestContext context, String formulaCode, Long varId, PricingFormulaVariableDTO dto) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVariable entity = findVariable(context, varId, formulaCode);
        validate(context, formulaCode, varId, dto);
        Map<String, Object> before = variableFields(entity);
        entity.update(context, dto);
        repo.save(entity);
        historyUtils.write(context,
                formula.getId(),
                entity.getVariableCode(),
                ConditionConstants.FormulaHistoryObjectType.VARIABLE,
                ConditionConstants.FormulaHistoryAction.UPDATE_VARIABLE,
                "Cập nhật biến: " + entity.getVariableCode(),
                FormulaHistoryUtils.diff(before, variableFields(entity)));
        return PricingFormulaVariableDTO.fromEntity(entity);
    }

    @Transactional
    public void delete(RequestContext context, String formulaCode, Long varId) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVariable entity = findVariable(context, varId, formulaCode);
        String deletedCode = entity.getVariableCode();
        Map<String, Object> before = variableFields(entity);
        repo.delete(entity);
        historyUtils.write(context,
                formula.getId(),
                deletedCode,
                ConditionConstants.FormulaHistoryObjectType.VARIABLE,
                ConditionConstants.FormulaHistoryAction.DELETE_VARIABLE,
                "Xóa biến: " + deletedCode,
                FormulaHistoryUtils.diff(before, Map.of()));
    }

    // -------------------------------------------------------------------------

    /** Snapshot các field nghiệp vụ của biến để ghi history (loại metadata + objectCode). */
    private static Map<String, Object> variableFields(PricingFormulaVariable v) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("variableName", v.getVariableName());
        fields.put("variableType", v.getVariableType());
        fields.put("sourceCode", v.getSourceCode());
        fields.put("valueField", v.getValueField());
        fields.put("aggregateType", v.getAggregateType());
        fields.put("constantValue", v.getConstantValue());
        fields.put("description", v.getDescription());
        return fields;
    }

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
        if (!ConditionConstants.VariableType.isValid(dto.getVariableType())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_variable_type_invalid);
        }
        if (ConditionConstants.VariableType.DATA_SOURCE.name().equals(dto.getVariableType())) {
            validateSourceAndField(context, dto.getSourceCode(), dto.getValueField());
        } else if (ConditionConstants.VariableType.CONSTANT.name().equals(dto.getVariableType())) {
            if (dto.getConstantValue() == null) {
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
