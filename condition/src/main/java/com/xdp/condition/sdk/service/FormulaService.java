package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.FormulaTreeNodeDTO;
import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.dto.PricingFormulaDTO;
import com.xdp.condition.sdk.model.PricingFormula;
import com.xdp.condition.sdk.model.PricingFormulaGroup;
import com.xdp.condition.sdk.model.PricingFormulaHistory;
import com.xdp.condition.sdk.repository.FormulaGroupRepo;
import com.xdp.condition.sdk.repository.FormulaHistoryRepo;
import com.xdp.condition.sdk.repository.FormulaRepo;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private PricePolicyRepo policyRepo;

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
        Long cid = context.getCompanyId();
        String kw = StringUtils.isBlank(keyword) ? "#" : "%" + keyword.trim().toLowerCase() + "%";

        // Group-first: Lấy tất cả group match keyword
        List<PricingFormulaGroup> groups = new ArrayList<>(groupRepo.searchAll(cid, kw));
        Set<String> matchedGroupCodes = groups.stream()
                .map(PricingFormulaGroup::getGroupCode)
                .collect(Collectors.toSet());

        // Formulas: Lấy tất cả công thức match keyword
        List<PricingFormula> formulas = repo.searchForTree(cid, kw);

        // Công thức mà group không có ở trên -> Cần lấy thêm
        List<String> extraGroupCodes = formulas.stream()
                .map(PricingFormula::getGroupCode)
                .filter(gc -> gc != null && !matchedGroupCodes.contains(gc))
                .distinct()
                .toList();
        if (!extraGroupCodes.isEmpty()) {
            groups.addAll(groupRepo.findByCompanyIdAndGroupCodeIn(cid, extraGroupCodes));
        }

        Map<String, List<PricingFormulaDTO>> byGroup = formulas.stream()
                .map(f -> {
                    PricingFormulaDTO dto = PricingFormulaDTO.fromEntity(f);
                    dto.setUsedCount(repo.countUsedByPolicy(cid, f.getFormulaCode()));
                    return dto;
                })
                .collect(Collectors.groupingBy(PricingFormulaDTO::getGroupCode));

        return groups.stream()
                .sorted(Comparator.comparing(PricingFormulaGroup::getGroupCode))
                .map(g -> FormulaTreeNodeDTO.builder()
                        .groupCode(g.getGroupCode())
                        .groupName(g.getGroupName())
                        .status(g.getStatus())
                        .formulas(byGroup.getOrDefault(g.getGroupCode(), List.of()))
                        .build())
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
                "Tạo công thức: " + entity.getFormulaName(),
                FormulaHistoryUtils.diff(Map.of(), formulaFields(entity)));
        return PricingFormulaDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaDTO update(RequestContext context, Long id, PricingFormulaDTO dto) {
        PricingFormula entity = findEntity(context, id);
        validate(context, id, dto);
        guardDeactivation(context, entity, dto);
        Map<String, Object> before = formulaFields(entity);
        entity.update(context, dto);
        repo.save(entity);
        writeHistory(context, entity.getId(), entity.getFormulaCode(),
                ConditionConstants.FormulaHistoryObjectType.FORMULA,
                ConditionConstants.FormulaHistoryAction.UPDATE,
                "Cập nhật công thức: " + entity.getFormulaName(),
                FormulaHistoryUtils.diff(before, formulaFields(entity)));
        return PricingFormulaDTO.fromEntity(entity);
    }

    @Transactional(readOnly = true)
    public List<PricingFormulaHistory> getHistory(RequestContext context, Long id) {
        PricingFormula entity = findEntity(context, id);
        return historyRepo.findByCompanyIdAndFormulaIdOrderByCreateDateDesc(context.getCompanyId(), entity.getId());
    }

    @Transactional(readOnly = true)
    public List<PricePolicyDTO> getUsedByPolicies(RequestContext context, String formulaCode) {
        findEntityByCode(context, formulaCode); // validate formula exists
        return policyRepo.findByFormulaCode(context.getCompanyId(), formulaCode)
                .stream()
                .map(PricePolicyDTO::fromEntity)
                .toList();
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

    void writeHistory(RequestContext context, Long formulaId, String objectCode,
                      ConditionConstants.FormulaHistoryObjectType objectType,
                      ConditionConstants.FormulaHistoryAction action,
                      String detail, Map<String, Object> details) {
        historyUtils.write(context, formulaId, objectCode, objectType, action, detail, details);
    }

    /** Snapshot các field nghiệp vụ của formula để ghi history (loại metadata + formulaCode). */
    private static Map<String, Object> formulaFields(PricingFormula f) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("formulaName", f.getFormulaName());
        fields.put("groupCode", f.getGroupCode());
        fields.put("formulaStatus", f.getFormulaStatus());
        fields.put("currentActiveVersion", f.getCurrentActiveVersion());
        fields.put("description", f.getDescription());
        return fields;
    }

    void saveEntity(PricingFormula formula) {
        repo.save(formula);
    }

    void assertVersionNotInUseByActivePolicy(RequestContext context, String formulaCode, String versionCode) {
        if (policyRepo.countActivePoliciesByFormulaVersion(context.getCompanyId(), formulaCode, versionCode) > 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_in_use_by_policy);
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void guardDeactivation(RequestContext context, PricingFormula entity, PricingFormulaDTO dto) {
        boolean currentlyActive = ConditionConstants.FormulaStatus.ACTIVE.name().equals(entity.getFormulaStatus());
        boolean becomingInactive = !ConditionConstants.FormulaStatus.ACTIVE.name().equals(dto.getFormulaStatus());
        if (currentlyActive && becomingInactive) {
            int count = policyRepo.countActivePoliciesByFormulaCode(context.getCompanyId(), entity.getFormulaCode());
            if (count > 0) {
                throw new BusinessException(ConditionConstants.ValidationCode.formula_has_active_policies);
            }
        }
    }

    private void validate(RequestContext context, Long currentId, PricingFormulaDTO dto) {
        if (StringUtils.isBlank(dto.getFormulaCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        if (StringUtils.isBlank(dto.getFormulaName()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), dto.getFormulaCode(), currentId)))
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
        if (StringUtils.isNotBlank(dto.getFormulaStatus())
                && !ConditionConstants.FormulaStatus.isValid(dto.getFormulaStatus()))
            throw new BusinessException(ConditionConstants.ValidationCode.formula_status_invalid);
        if (StringUtils.isNotBlank(dto.getGroupCode())
                && !groupRepo.existsByCompanyIdAndGroupCode(context.getCompanyId(), dto.getGroupCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.formula_group_not_found);
    }
}
