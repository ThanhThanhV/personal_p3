package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.dto.PricePolicyFullRequestDTO;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.dto.search.PricePolicySearch;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class PricePolicyService {

    private static final String REF_TYPE = "PRICE_POLICY";

    @Autowired
    private PricePolicyRepo repo;

    @Autowired
    private BusinessRuleConditionBuildService conditionBuildService;

    @Autowired
    private PricePolicyRuleService ruleService;

    @Transactional(readOnly = true)
    public PricePolicyDTO getById(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(entity);
        dto.buildConfigWorkflow();
        return dto;
    }

    @Transactional(readOnly = true)
    public Page<PricePolicyDTO> list(RequestContext context, PricePolicySearch search) {
        String keyword = StringUtils.isBlank(search.getKeyword())
                ? "#"
                : "%" + search.getKeyword().trim().toLowerCase() + "%";
        int status = search.getStatus() != null ? search.getStatus() : -1;
        Page<PricePolicy> page = repo.search(
                context.getCompanyId(),
                keyword,
                status,
                search.getState(),
                PageRequest.of(search.getPage(), search.getSize())
        );
        return page.map(PricePolicyDTO::fromEntity);
    }

    @Transactional
    public PricePolicyDTO create(RequestContext context, PricePolicyDTO request) {
        validate(context, -1L, request);
        PricePolicy entity = PricePolicy.of(context, request);
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
        dto.buildConfigWorkflow();
        return dto;
    }

    @Transactional
    public PricePolicyDTO update(RequestContext context, Long id, PricePolicyDTO request) {
        PricePolicy entity = findEntity(context, id);
        ensureEditable(entity);
        validate(context, id, request);
        entity.update(context, request);
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Gửi chính sách lên duyệt: DRAFT → PENDING_APPROVE.
     */
    @Transactional
    public PricePolicyDTO submit(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        if (!"DRAFT".equals(entity.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
        entity.setState("PENDING_APPROVE");
        entity.setModifiedDate(Instant.now());
        entity.setUpdateBy(context.getRequester());
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Phê duyệt chính sách: PENDING_APPROVE → APPROVED.
     */
    @Transactional
    public PricePolicyDTO approve(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        if (!"PENDING_APPROVE".equals(entity.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
        entity.setState("APPROVED");
        entity.setModifiedDate(Instant.now());
        entity.setUpdateBy(context.getRequester());
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Từ chối chính sách: PENDING_APPROVE → REJECTED.
     */
    @Transactional
    public PricePolicyDTO reject(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        if (!"PENDING_APPROVE".equals(entity.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
        entity.setState("REJECTED");
        entity.setModifiedDate(Instant.now());
        entity.setUpdateBy(context.getRequester());
        PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Xoá mềm chính sách (status = 0). Chỉ được xoá khi state == DRAFT.
     */
    @Transactional
    public void delete(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        ensureEditable(entity);
        entity.setStatus(0);
        entity.setModifiedDate(Instant.now());
        entity.setUpdateBy(context.getRequester());
        repo.save(entity);
    }

    // -------------------------------------------------------------------------
    // Conditions (Tab 2)
    // -------------------------------------------------------------------------

    /**
     * Load cây điều kiện từ DB về nested Map cho FE.
     * Trả null nếu chưa có điều kiện nào.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getConditions(RequestContext context, Long id) {
        findEntity(context, id); // verify tồn tại và thuộc company
        return conditionBuildService.buildConfigsFromDb(context.getCompanyId(), REF_TYPE, id);
    }

    /**
     * Lưu (replace) toàn bộ cây điều kiện. Chỉ được gọi khi state == DRAFT.
     */
    @Transactional
    public void saveConditions(RequestContext context, Long id, Map<String, Object> conditionTree) {
        PricePolicy entity = findEntity(context, id);
        ensureEditable(entity);
        conditionBuildService.rebuildConditions(context, REF_TYPE, id, conditionTree);
    }

    // -------------------------------------------------------------------------
    // Full save (Tab 1 + Tab 2 + Tab 3 trong 1 transaction)
    // -------------------------------------------------------------------------

    /**
     * Tạo mới toàn bộ chính sách giá (general + conditions + rule) trong 1 transaction.
     */
    @Transactional
    public PricePolicyDTO createFull(RequestContext context, PricePolicyFullRequestDTO request) {
        validate(context, -1L, request.getGeneral());
        PricePolicy entity = PricePolicy.of(context, request.getGeneral());
        repo.save(entity);
        repo.flush();

        if (request.getConditions() != null) {
            conditionBuildService.rebuildConditions(context, REF_TYPE, entity.getId(), request.getConditions());
        }
        if (request.getRule() != null && !StringUtils.isBlank(request.getRule().getMethod())) {
            ruleService.saveRule(context, entity.getId(), request.getRule());
        }

        PricePolicyDTO dto = PricePolicyDTO.fromEntity(entity);
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Cập nhật toàn bộ chính sách giá DRAFT (general + conditions + rule) trong 1 transaction.
     */
    @Transactional
    public PricePolicyDTO updateFull(RequestContext context, Long id, PricePolicyFullRequestDTO request) {
        PricePolicy entity = findEntity(context, id);
        ensureEditable(entity);
        validate(context, id, request.getGeneral());
        entity.update(context, request.getGeneral());
        repo.save(entity);

        if (request.getConditions() != null) {
            conditionBuildService.rebuildConditions(context, REF_TYPE, id, request.getConditions());
        }
        if (request.getRule() != null && !StringUtils.isBlank(request.getRule().getMethod())) {
            ruleService.saveRule(context, id, request.getRule());
        }

        PricePolicyDTO dto = PricePolicyDTO.fromEntity(entity);
        dto.buildConfigWorkflow();
        return dto;
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private PricePolicy findEntity(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicy.class, id));
    }

    /** Chỉ chính sách ở trạng thái DRAFT mới được chỉnh sửa hoặc xoá. */
    private void ensureEditable(PricePolicy entity) {
        if (!"DRAFT".equals(entity.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
    }

    private void validate(RequestContext context, Long currentId, PricePolicyDTO dto) {
        if (StringUtils.isBlank(dto.getCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_code_blank);
        if (StringUtils.isBlank(dto.getName()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_name_blank);
        if (StringUtils.isBlank(dto.getSourceCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_source_blank);
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), dto.getCode(), currentId)))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_code_existed);
    }
}
