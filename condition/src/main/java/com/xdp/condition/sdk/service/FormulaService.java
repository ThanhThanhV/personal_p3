package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.FormulaTreeNodeDTO;
import com.xdp.condition.sdk.dto.PricingFormulaDTO;
import com.xdp.condition.sdk.model.PricingFormula;
import com.xdp.condition.sdk.model.PricingFormulaGroup;
import com.xdp.condition.sdk.model.PricingFormulaHistory;
import com.xdp.condition.sdk.repository.FormulaGroupRepo;
import com.xdp.condition.sdk.repository.FormulaHistoryRepo;
import com.xdp.condition.sdk.repository.FormulaRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.FormulaHistoryUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.SnowflakeId;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FormulaService {

    @Autowired
    private FormulaRepo repo;

    @Autowired
    private FormulaGroupRepo groupRepo;

    @Autowired
    private FormulaHistoryRepo historyRepo;

    @Autowired
    private FormulaHistoryUtils historyUtils;

    @Transactional(readOnly = true)
    public Page<PricingFormulaDTO> search(RequestContext context, Map<String, Object> filter, Pageable pageable) {
        String rawKeyword = filter != null ? (String) filter.get("keyword") : null;
        String keyword = StringUtils.isBlank(rawKeyword)
                ? "#"
                : "%" + rawKeyword.trim().toLowerCase() + "%";

        String rawGroupCode = filter != null ? (String) filter.get("groupCode") : null;
        String groupCode = StringUtils.isBlank(rawGroupCode) ? "#" : rawGroupCode.trim();

        Object rawStatus = filter != null ? filter.get("status") : null;
        int status = rawStatus instanceof Number n ? n.intValue() : -1;

        return repo.search(context.getCompanyId(), keyword, groupCode, status, pageable)
                   .map(entity -> {
                       PricingFormulaDTO dto = PricingFormulaDTO.fromEntity(entity);
                       dto.setUsedCount(repo.countUsedByPolicy(context.getCompanyId(), entity.getFormulaCode()));
                       return dto;
                   });
    }

    @Transactional(readOnly = true)
    public List<FormulaTreeNodeDTO> searchTree(RequestContext context, String keyword) {
        String kw = StringUtils.isBlank(keyword) ? "#" : "%" + keyword.trim().toLowerCase() + "%";

        List<PricingFormula> formulas = repo.searchForTree(context.getCompanyId(), kw);
        if (formulas.isEmpty()) return List.of();

        Map<String, List<PricingFormulaDTO>> byGroup = formulas.stream()
                .map(f -> {
                    PricingFormulaDTO dto = PricingFormulaDTO.fromEntity(f);
                    dto.setUsedCount(repo.countUsedByPolicy(context.getCompanyId(), f.getFormulaCode()));
                    return dto;
                })
                .collect(Collectors.groupingBy(PricingFormulaDTO::getGroupCode));

        List<PricingFormulaGroup> groups = groupRepo.findByCompanyIdAndGroupCodeIn(
                context.getCompanyId(), new ArrayList<>(byGroup.keySet()));
        Map<String, PricingFormulaGroup> groupMap = groups.stream()
                .collect(Collectors.toMap(PricingFormulaGroup::getGroupCode, g -> g));

        return byGroup.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> {
                    PricingFormulaGroup g = groupMap.get(e.getKey());
                    return FormulaTreeNodeDTO.builder()
                            .groupCode(e.getKey())
                            .groupName(g != null ? g.getGroupName() : e.getKey())
                            .status(g != null ? g.getStatus() : 1)
                            .formulas(e.getValue())
                            .build();
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public PricingFormulaDTO getById(RequestContext context, Long id) {
        PricingFormula entity = findEntity(context, id);
        PricingFormulaDTO dto = PricingFormulaDTO.fromEntity(entity);
        dto.setUsedCount(repo.countUsedByPolicy(context.getCompanyId(), entity.getFormulaCode()));
        return dto;
    }

    @Transactional
    public PricingFormulaDTO create(RequestContext context, PricingFormulaDTO dto) {
        validate(context, -1L, dto);
        PricingFormula entity = PricingFormula.of(context, dto);
        repo.save(entity);
        writeHistory(context, entity.getId(), entity.getFormulaCode(),
                ConditionConstants.FormulaHistoryObjectType.FORMULA,
                ConditionConstants.FormulaHistoryAction.CREATE,
                "Tạo công thức: " + entity.getFormulaName());
        return PricingFormulaDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaDTO update(RequestContext context, Long id, PricingFormulaDTO dto) {
        PricingFormula entity = findEntity(context, id);
        validate(context, id, dto);
        entity.update(context, dto);
        repo.save(entity);
        writeHistory(context, entity.getId(), entity.getFormulaCode(),
                ConditionConstants.FormulaHistoryObjectType.FORMULA,
                ConditionConstants.FormulaHistoryAction.UPDATE,
                "Cập nhật công thức: " + entity.getFormulaName());
        return PricingFormulaDTO.fromEntity(entity);
    }

    @Transactional(readOnly = true)
    public List<PricingFormulaHistory> getHistory(RequestContext context, Long id) {
        PricingFormula entity = findEntity(context, id);
        return historyRepo.findByCompanyIdAndFormulaIdOrderByCreateDateDesc(context.getCompanyId(), entity.getId());
    }

    // -------------------------------------------------------------------------
    // Package-visible helpers (dùng bởi FormulaVariableService, FormulaVersionService)
    // -------------------------------------------------------------------------

    PricingFormula findEntity(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PricingFormula.class, id));
    }

    PricingFormula findEntityByCode(RequestContext context, String formulaCode) {
        return repo.findByCompanyIdAndFormulaCode(context.getCompanyId(), formulaCode)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.not_found_data));
    }

    void writeHistory(RequestContext context, Long formulaId, String objectCode,
                      ConditionConstants.FormulaHistoryObjectType objectType,
                      ConditionConstants.FormulaHistoryAction action,
                      String detail) {
        historyUtils.write(context, formulaId, objectCode, objectType, action, detail);
    }

    void saveEntity(PricingFormula formula) {
        repo.save(formula);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void validate(RequestContext context, Long currentId, PricingFormulaDTO dto) {
        if (StringUtils.isBlank(dto.getFormulaCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        if (StringUtils.isBlank(dto.getFormulaName()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), dto.getFormulaCode(), currentId)))
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
    }
}
