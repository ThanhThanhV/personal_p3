package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricingFormulaGroupDTO;
import com.xdp.condition.sdk.model.PricingFormulaGroup;
import com.xdp.condition.sdk.repository.FormulaGroupRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class FormulaGroupService {

    @Autowired
    private FormulaGroupRepo repo;

    @Transactional(readOnly = true)
    public Page<PricingFormulaGroupDTO> search(RequestContext context, Map<String, Object> filter, Pageable pageable) {
        String rawKeyword = filter != null ? (String) filter.get("keyword") : null;
        String keyword = StringUtils.isBlank(rawKeyword)
                ? "#"
                : "%" + rawKeyword.trim().toLowerCase() + "%";

        Object rawStatus = filter != null ? filter.get("status") : null;
        int status = rawStatus instanceof Number n ? n.intValue() : -1;

        return repo.search(context.getCompanyId(), keyword, status, pageable)
                   .map(PricingFormulaGroupDTO::fromEntity);
    }

    @Transactional
    public PricingFormulaGroupDTO create(RequestContext context, PricingFormulaGroupDTO dto) {
        validate(context, -1L, dto);
        PricingFormulaGroup entity = PricingFormulaGroup.of(context, dto);
        repo.save(entity);
        return PricingFormulaGroupDTO.fromEntity(entity);
    }

    @Transactional
    public PricingFormulaGroupDTO update(RequestContext context, Long id, PricingFormulaGroupDTO dto) {
        PricingFormulaGroup entity = findEntity(context, id);
        validate(context, id, dto);
        entity.update(context, dto);
        repo.save(entity);
        return PricingFormulaGroupDTO.fromEntity(entity);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private PricingFormulaGroup findEntity(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PricingFormulaGroup.class, id));
    }

    private void validate(RequestContext context, Long currentId, PricingFormulaGroupDTO dto) {
        if (StringUtils.isBlank(dto.getGroupCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        if (StringUtils.isBlank(dto.getGroupName()))
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), dto.getGroupCode(), currentId)))
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
    }
}
