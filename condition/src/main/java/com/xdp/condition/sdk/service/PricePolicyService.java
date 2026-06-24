package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PricePolicyDTO;
import com.xdp.condition.sdk.dto.PricePolicyFullRequestDTO;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.dto.PricePolicyItemEffectiveDTO;
import com.xdp.condition.sdk.dto.search.PricePolicySearch;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.model.PricePublishRun;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_inv.sdk.dto.request.WorkflowRequest;
import com.xdp.workflow.sdk.service.WorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class PricePolicyService {

    private static final String REF_TYPE = ConditionConstants.WorkflowRootType.PRICE_POLICY.name();
    private static final String ENTITY_NAME = ConditionConstants.Entity.price_policy.getValue();

    @Autowired
    private PricePolicyRepo repo;

    @Autowired
    private BusinessRuleConditionBuildService conditionBuildService;

    @Autowired
    private PricePolicyRuleService ruleService;

    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private PricePublishRunService publishRunService;

    @Autowired
    private PricePolicyActionLogService actionLogService;

    @Autowired
    private PricePolicyItemEffectiveService itemEffectiveService;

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
        return actionLogService.logAction(
                context, entity.getId(), entity.getCode(),
                ConditionConstants.ACTION_SUBMIT, "PricePolicyService.submit",
                () -> {
                    if (!ConditionConstants.STATE_DRAFT.equals(entity.getState())) {
                        throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
                    }
                    entity.setState(ConditionConstants.STATE_PENDING_APPROVE);
                    entity.setModifiedDate(Instant.now());
                    entity.setUpdateBy(context.getRequester());
                    PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
                    dto.buildConfigWorkflow();
                    return dto;
                },
                true
        ).result();
    }

    /**
     * Phê duyệt chính sách: PENDING_APPROVE → chạy publish engine → APPROVED.
     * Validate state, tính giá, ghi item_price, ghi history, set policy.state=APPROVED.
     */
    @Transactional
    public PricePublishRun approve(RequestContext context, Long id) throws Exception {
        return publishRunService.publish(context, id);
    }

    /**
     * Từ chối chính sách: PENDING_APPROVE → REJECTED.
     */
    @Transactional
    public PricePolicyDTO reject(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        return actionLogService.logAction(
                context, entity.getId(), entity.getCode(),
                ConditionConstants.ACTION_REJECT, "PricePolicyService.reject",
                () -> {
                    if (!ConditionConstants.STATE_PENDING_APPROVE.equals(entity.getState())) {
                        throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
                    }
                    entity.setState(ConditionConstants.STATE_REJECTED);
                    entity.setModifiedDate(Instant.now());
                    entity.setUpdateBy(context.getRequester());
                    PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
                    dto.buildConfigWorkflow();
                    return dto;
                },
                true
        ).result();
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
        if (request.getItemEffectives() != null) {
            itemEffectiveService.saveAll(context, entity.getId(), request.getItemEffectives());
        }

        PricePolicyDTO dto = PricePolicyDTO.fromEntity(entity);
        dto.buildConfigWorkflow();
        return dto;
    }

    /**
     * Cập nhật toàn bộ chính sách giá DRAFT (general + conditions + rule + itemEffectives) trong 1 transaction.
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
        if (request.getItemEffectives() != null) {
            itemEffectiveService.saveAll(context, id, request.getItemEffectives());
        }

        PricePolicyDTO dto = PricePolicyDTO.fromEntity(entity);
        dto.buildConfigWorkflow();
        return dto;
    }

    // -------------------------------------------------------------------------
    // Workflow integration
    // -------------------------------------------------------------------------

    /**
     * Gửi chính sách vào XDP Workflow engine: DRAFT → PENDING_APPROVE.
     * Thay thế submit() — gọi workflowService.startRequest() thay vì tự set state.
     */
    @Transactional
    public PricePolicyDTO startRequest(RequestContext context, Long id) {
        PricePolicy entity = findEntity(context, id);
        return actionLogService.logAction(
                context, entity.getId(), entity.getCode(),
                ConditionConstants.ACTION_START_REQUEST, "PricePolicyService.startRequest",
                () -> {
                    if (!ConditionConstants.STATE_DRAFT.equals(entity.getState())) {
                        throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
                    }
                    Map<String, Object> variables = Map.of(
                            "id", entity.getId(),
                            "code", entity.getCode() != null ? entity.getCode() : "",
                            "name", entity.getName() != null ? entity.getName() : ""
                    );
                    try {
                        workflowService.startRequest(
                                context,
                                entity.getId(),
                                ENTITY_NAME,
                                ConditionConstants.WorkflowRootType.PRICE_POLICY.name(),
                                entity.getName(),
                                variables
                        );
                    } catch (Exception ex) {
                        log.error("---> PricePolicyService.startRequest() FAILED id={}: {}", id, ex.getMessage(), ex);
                        throw new BusinessException(ex.getMessage());
                    }
                    entity.setState(ConditionConstants.STATE_PENDING_APPROVE);
                    entity.setModifiedDate(Instant.now());
                    entity.setUpdateBy(context.getRequester());
                    PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
                    dto.buildConfigWorkflow();
                    return dto;
                },
                true
        ).result();
    }

    /**
     * Callback từ workflow engine sau khi approver hoàn thành task.
     * status=1 (APPROVED) → state="APPROVED"; status=3 (REJECTED) → state="REJECTED".
     * status null/khong xac dinh (vi du task bi remove/withdraw) → revert ve CANCELED,
     * khong duoc suy doan thanh APPROVED/REJECTED de tranh publish gia sai.
     */
    @Transactional
    public void finishRequest(RequestContext context, Integer status, WorkflowRequest request) throws Exception {
        log.info("---> PricePolicyService.finishRequest() START cid={}, uid={}, status={}, request={}",
                context.getCompanyId(), context.getRequester(), status, request);

        Long rootId = request.getRootId() != null ? request.getRootId() : 0L;
        PricePolicy entity = findEntity(context, rootId);

        log.info("---> PricePolicyService.finishRequest() found entity id={}, code={}, currentState={}",
                entity.getId(), entity.getCode(), entity.getState());

        String newState;
        if (Objects.equals(status, ConditionConstants.STATUS_APPROVED)) {
            newState = ConditionConstants.STATE_APPROVED;
        } else if (Objects.equals(status, ConditionConstants.STATUS_REJECTED)) {
            newState = ConditionConstants.STATE_REJECTED;
        } else {
            log.warn("---> PricePolicyService.finishRequest() unrecognized status={} for id={} -> reverting to CANCELED", status, rootId);
            newState = ConditionConstants.STATE_CANCELED;
        }

        log.info("---> PricePolicyService.finishRequest() id={}, status={} -> newState={}", rootId, status, newState);

        entity.setState(newState);
        entity.setModifiedDate(Instant.now());
        entity.setUpdateBy(context.getRequester());
        repo.save(entity);

        if (ConditionConstants.STATE_APPROVED.equals(newState)) {
            log.info("---> PricePolicyService.finishRequest() id={} APPROVED -> triggering publish", rootId);
            publishRunService.publish(context, entity.getId());
        }
    }

    /**
     * Huỷ request đang PENDING_APPROVE — revert về DRAFT.
     */
    @Transactional
    public PricePolicyDTO cancelRequest(RequestContext context, Integer status, WorkflowRequest request) {
        Long rootId = request.getRootId() != null ? request.getRootId() : 0L;
        PricePolicy entity = findEntity(context, rootId);
        return actionLogService.logAction(
                context, entity.getId(), entity.getCode(),
                ConditionConstants.ACTION_CANCEL_REQUEST, "PricePolicyService.cancelRequest",
                () -> {
                    try {
                        workflowService.cancelRequest(
                                context,
                                entity.getId(),
                                ENTITY_NAME,
                                ConditionConstants.WorkflowRootType.PRICE_POLICY.name()
                        );
                    } catch (Exception ex) {
                        log.error("---> PricePolicyService.cancelRequest() FAILED id={}: {}", rootId, ex.getMessage(), ex);
                        throw new BusinessException(ex.getMessage());
                    }
                    entity.setState(ConditionConstants.STATE_CANCELED);
                    entity.setModifiedDate(Instant.now());
                    entity.setUpdateBy(context.getRequester());
                    PricePolicyDTO dto = PricePolicyDTO.fromEntity(repo.save(entity));
                    dto.buildConfigWorkflow();
                    return dto;
                },
                true
        ).result();
    }

    /**
     * Đếm số chính sách giá đang ở PENDING_APPROVE của company — dùng cho badge FE.
     */
    @Transactional(readOnly = true)
    public Long countTask(RequestContext context) {
        return repo.countPendingApprove(context.getCompanyId());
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
        if (!ConditionConstants.STATE_DRAFT.equals(entity.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
    }

    private void validate(RequestContext context, Long currentId, PricePolicyDTO dto) {
        if (StringUtils.isBlank(dto.getCode()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_code_blank);
        if (dto.getCode().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_code_too_long);
        if (StringUtils.isBlank(dto.getName()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_name_blank);
        if (dto.getName().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_name_too_long);
        if (dto.getPolicyGroup() != null && dto.getPolicyGroup().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_group_too_long);
//        if (dto.getDataSourceId() == null)
//            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_source_blank);
        if (StringUtils.isBlank(dto.getCurrency()))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_currency_blank);
        if (Boolean.TRUE.equals(repo.existsCode(context.getCompanyId(), dto.getCode(), currentId)))
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_code_existed);
    }
}
