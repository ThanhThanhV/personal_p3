package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricingFormulaVersionDTO;
import com.xdp.condition.sdk.model.PricingFormula;
import com.xdp.condition.sdk.model.PricingFormulaVersion;
import com.xdp.condition.sdk.repository.FormulaVersionRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.FormulaHistoryUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.SnowflakeId;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FormulaVersionService {

    @Autowired
    private FormulaVersionRepo repo;

    @Autowired
    private FormulaService formulaService;

    @Autowired
    private FormulaHistoryUtils historyUtils;

    @Transactional(readOnly = true)
    public List<PricingFormulaVersionDTO> list(RequestContext context, String formulaCode) {
        formulaService.findEntityByCode(context, formulaCode);
        return repo.findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(context.getCompanyId(), formulaCode)
                   .stream()
                   .map(PricingFormulaVersionDTO::fromEntity)
                   .toList();
    }

    @Transactional(readOnly = true)
    public PricingFormulaVersionDTO getById(RequestContext context, String formulaCode, Long versionId) {
        PricingFormulaVersion entity = findVersion(context, versionId, formulaCode);
        return PricingFormulaVersionDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaVersionDTO create(RequestContext context, String formulaCode, PricingFormulaVersionDTO dto) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        validate(dto);
        long count = repo.countByCompanyIdAndFormulaCode(context.getCompanyId(), formulaCode);
        String versionCode = "v" + (count + 1);

        PricingFormulaVersion entity = PricingFormulaVersion.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaCode(formulaCode)
                .versionCode(versionCode)
                .publishStatus(ConditionConstants.FormulaVersionStatus.DRAFT.name())
                .effectiveFrom(dto.getEffectiveFrom())
                .effectiveTo(dto.getEffectiveTo())
                .expression(dto.getExpression())
                .status(1)
                .createBy(context.getRequester())
                .build();
        repo.save(entity);

        historyUtils.write(context,
                formula.getId(),
                versionCode,
                ConditionConstants.FormulaHistoryObjectType.VERSION,
                ConditionConstants.FormulaHistoryAction.CREATE,
                "Tạo phiên bản: " + versionCode,
                FormulaHistoryUtils.diff(Map.of(), versionFields(entity)));
        return PricingFormulaVersionDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaVersionDTO update(RequestContext context, String formulaCode, Long versionId,
                                           PricingFormulaVersionDTO dto) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVersion entity = findVersion(context, versionId, formulaCode);

        if (!ConditionConstants.FormulaVersionStatus.DRAFT.name().equals(entity.getPublishStatus())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_must_be_draft);
        }
        validate(dto);

        Map<String, Object> before = versionFields(entity);
        entity.setEffectiveFrom(dto.getEffectiveFrom());
        entity.setEffectiveTo(dto.getEffectiveTo());
        entity.setExpression(dto.getExpression());
        entity.setUpdateBy(context.getRequester());
        repo.save(entity);

        historyUtils.write(context,
                formula.getId(),
                entity.getVersionCode(),
                ConditionConstants.FormulaHistoryObjectType.VERSION,
                ConditionConstants.FormulaHistoryAction.UPDATE,
                "Cập nhật phiên bản: " + entity.getVersionCode(),
                FormulaHistoryUtils.diff(before, versionFields(entity)));
        return PricingFormulaVersionDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaVersionDTO activateVersion(RequestContext context, String formulaCode, Long versionId) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVersion target = findVersion(context, versionId, formulaCode);

        // Snapshot trạng thái chuyển tiếp trước khi mutate (publishStatus + currentActiveVersion).
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("publishStatus", target.getPublishStatus());
        before.put("currentActiveVersion", formula.getCurrentActiveVersion());

        // Cho phép nhiều version cùng ACTIVE — không archive version đang ACTIVE.
        target.setPublishStatus(ConditionConstants.FormulaVersionStatus.ACTIVE.name());
        target.setUpdateBy(context.getRequester());
        repo.save(target);

        // currentActiveVersion luôn trỏ tới version mới nhất được activate.
        formula.setCurrentActiveVersion(target.getVersionCode());
        formula.setUpdateBy(context.getRequester());
        formulaService.saveEntity(formula);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("publishStatus", target.getPublishStatus());
        after.put("currentActiveVersion", formula.getCurrentActiveVersion());

        historyUtils.write(context,
                formula.getId(),
                target.getVersionCode(),
                ConditionConstants.FormulaHistoryObjectType.VERSION,
                ConditionConstants.FormulaHistoryAction.ACTIVATE,
                "Kích hoạt phiên bản: " + target.getVersionCode(),
                FormulaHistoryUtils.diff(before, after));
        return PricingFormulaVersionDTO.fromEntity(target);
    }

    @Transactional
    public PricingFormulaVersionDTO deactivateVersion(RequestContext context, String formulaCode, Long versionId) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVersion target = findVersion(context, versionId, formulaCode);

        if (!ConditionConstants.FormulaVersionStatus.ACTIVE.name().equals(target.getPublishStatus())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_must_be_active);
        }

        // Chặn deactivate nếu vẫn còn policy còn hiệu lực dùng đúng version này.
        formulaService.assertVersionNotInUseByActivePolicy(context, formulaCode, target.getVersionCode());

        Map<String, Object> before = versionFields(target);
        target.setPublishStatus(ConditionConstants.FormulaVersionStatus.INACTIVE.name());
        target.setUpdateBy(context.getRequester());
        repo.save(target);

        historyUtils.write(context,
                formula.getId(),
                target.getVersionCode(),
                ConditionConstants.FormulaHistoryObjectType.VERSION,
                ConditionConstants.FormulaHistoryAction.ARCHIVE,
                "Lưu trữ phiên bản: " + target.getVersionCode(),
                FormulaHistoryUtils.diff(before, versionFields(target)));
        return PricingFormulaVersionDTO.fromEntity(target);
    }

    @Transactional
    public PricingFormulaVersionDTO cloneVersion(RequestContext context, String formulaCode, Long versionId) {
        PricingFormula formula = formulaService.findEntityByCode(context, formulaCode);
        PricingFormulaVersion source = findVersion(context, versionId, formulaCode);

        long count = repo.countByCompanyIdAndFormulaCode(context.getCompanyId(), formulaCode);
        String versionCode = "v" + (count + 1);

        PricingFormulaVersion clone = PricingFormulaVersion.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaCode(formulaCode)
                .versionCode(versionCode)
                .publishStatus(ConditionConstants.FormulaVersionStatus.DRAFT.name())
                .effectiveFrom(source.getEffectiveFrom())
                .effectiveTo(source.getEffectiveTo())
                .expression(source.getExpression())
                .status(1)
                .createBy(context.getRequester())
                .build();
        repo.save(clone);

        // Treated as a create: all clone fields oldValue null, plus clonedFrom.
        Map<String, Object> after = versionFields(clone);
        after.put("clonedFrom", source.getVersionCode());

        historyUtils.write(context,
                formula.getId(),
                versionCode,
                ConditionConstants.FormulaHistoryObjectType.VERSION,
                ConditionConstants.FormulaHistoryAction.CLONE,
                "Sao chép từ " + source.getVersionCode() + " → " + versionCode,
                FormulaHistoryUtils.diff(Map.of(), after));
        return PricingFormulaVersionDTO.fromEntity(clone);
    }

    // -------------------------------------------------------------------------

    /** Validate dữ liệu đầu vào của version: expression bắt buộc + khoảng hiệu lực hợp lệ. */
    private void validate(PricingFormulaVersionDTO dto) {
        if (StringUtils.isBlank(dto.getExpression())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_expression_blank);
        }
        if (dto.getEffectiveFrom() != null && dto.getEffectiveTo() != null
                && dto.getEffectiveTo().isBefore(dto.getEffectiveFrom())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_effective_range_invalid);
        }
    }

    /** Snapshot các field nghiệp vụ của version để ghi history (loại metadata + versionCode). */
    private static Map<String, Object> versionFields(PricingFormulaVersion v) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("publishStatus", v.getPublishStatus());
        fields.put("effectiveFrom", v.getEffectiveFrom());
        fields.put("effectiveTo", v.getEffectiveTo());
        fields.put("expression", v.getExpression());
        return fields;
    }

    private PricingFormulaVersion findVersion(RequestContext context, Long versionId, String formulaCode) {
        PricingFormulaVersion entity = repo.findByCompanyIdAndId(context.getCompanyId(), versionId)
                .orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.formula_version_not_found));
        if (!formulaCode.equals(entity.getFormulaCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.formula_version_not_found);
        }
        return entity;
    }
}
