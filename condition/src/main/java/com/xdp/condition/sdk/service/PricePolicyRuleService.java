package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.dto.PricePolicyRuleDTO;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PricePolicy;
import com.xdp.condition.sdk.model.PricePolicyRule;
import com.xdp.condition.sdk.repository.PriceDataSourceFieldRepo;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
import com.xdp.condition.sdk.repository.PricePolicyRepo;
import com.xdp.condition.sdk.repository.PricePolicyRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.md.sdk.utils.ApplicationConstants;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PricePolicyRuleService {

    private static final String FORMULA = "FORMULA";

    @Autowired private PricePolicyRuleRepo ruleRepo;
    @Autowired private PricePolicyRepo policyRepo;
    @Autowired private PriceDataSourceRepo sourceRepo;
    @Autowired private PriceDataSourceFieldRepo fieldRepo;

    /**
     * Lấy rule hiện tại của policy.
     * Nếu chưa có rule → trả về DTO rỗng với method mặc định SOURCE_PRICE.
     * Luôn populate {@code sourceFields} (isBase=true) từ nguồn dữ liệu của policy.
     */
    @Transactional(readOnly = true)
    public PricePolicyRuleDTO getRule(RequestContext context, Long policyId) {
        PricePolicy policy = findPolicy(context, policyId);

        PricePolicyRuleDTO dto = ruleRepo
                .findByCompanyIdAndPolicyIdAndStatus(context.getCompanyId(), policyId, ConditionConstants.ACTIVE)
                .map(PricePolicyRuleDTO::fromEntity)
                .orElseGet(() -> {
                    PricePolicyRuleDTO empty = new PricePolicyRuleDTO();
                    empty.setMethod(ConditionConstants.SOURCE_PRICE);
                    empty.setRoundingType("NONE");
                    return empty;
                });

        dto.setSourceFields(loadBaseFields(policy.getDataSourceId()));
        return dto;
    }

    /**
     * Upsert rule — tạo mới nếu chưa có, cập nhật nếu đã có.
     * Chỉ được gọi khi policy ở trạng thái DRAFT.
     */
    @Transactional
    public PricePolicyRuleDTO saveRule(RequestContext context, Long policyId, PricePolicyRuleDTO dto) {
        PricePolicy policy = findPolicy(context, policyId);
        ensureEditable(policy);
        validate(dto);

        Optional<PricePolicyRule> existing =
                ruleRepo.findByCompanyIdAndPolicyIdAndStatus(context.getCompanyId(), policyId, ConditionConstants.ACTIVE);

        PricePolicyRule saved;
        if (existing.isPresent()) {
            PricePolicyRule rule = existing.get();
            rule.update(context, dto);
            saved = ruleRepo.save(rule);
        } else {
            saved = ruleRepo.save(PricePolicyRule.of(context, policyId, dto));
        }

        PricePolicyRuleDTO result = PricePolicyRuleDTO.fromEntity(saved);
        result.setSourceFields(loadBaseFields(policy.getDataSourceId()));
        return result;
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private PricePolicy findPolicy(RequestContext context, Long policyId) {
        return policyRepo.findByCompanyIdAndId(context.getCompanyId(), policyId)
                .orElseThrow(() -> new EntityNotFoundException(PricePolicy.class, policyId));
    }

    private void ensureEditable(PricePolicy policy) {
        if (!ConditionConstants.STATE_DRAFT.equals(policy.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
    }

    private void validate(PricePolicyRuleDTO dto) {
        if (StringUtils.isBlank(dto.getMethod())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_method_blank);
        }

        switch (dto.getMethod()) {
            case ConditionConstants.FIX_PRICE -> {
                if (dto.getFixedPrice() == null)
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_fixed_price_required);
                // Khong thiet lap cong thuc -> sourceCode bat buoc
                if (StringUtils.isBlank(dto.getSourceCode()))
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_source_code_required);
            }
            case FORMULA -> {
                if (StringUtils.isBlank(dto.getFormulaCode()))
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_formula_code_required);
                if (StringUtils.isBlank(dto.getFormulaVersion()))
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_formula_version_required);
                if (dto.getJoinField() == null || dto.getJoinField().isEmpty())
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_join_field_required);
                // Dual-mode: join-key dẫn dắt bằng itemId HOẶC itemCode (xác định chiều lookup khi tính giá)
                boolean hasItemId   = dto.getJoinField().stream().anyMatch("itemId"::equals);
                boolean hasItemCode = dto.getJoinField().stream().anyMatch("itemCode"::equals);
                if (!hasItemId && !hasItemCode)
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_join_field_item_key_required);
                // Co cong thuc -> sourceCode khong duoc dung toi, bo qua khong validate
            }
            default -> {
                // SOURCE_PRICE, SOURCE_PLUS_PERCENT, SOURCE_PLUS_AMOUNT — khong thiet lap cong thuc -> sourceCode bat buoc
                if (StringUtils.isBlank(dto.getBaseField()))
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_base_field_required);
                if (ConditionConstants.SOURCE_PLUS_PERCENT.equals(dto.getMethod()) && dto.getMarkupPercent() == null)
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_markup_percent_required);
                if (ConditionConstants.SOURCE_PLUS_AMOUNT.equals(dto.getMethod()) && dto.getMarkupAmount() == null)
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_markup_amount_required);
                if (StringUtils.isBlank(dto.getSourceCode()))
                    throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_source_code_required);
            }
        }

        if (dto.getMinPrice() != null && dto.getMaxPrice() != null
                && dto.getMinPrice().compareTo(dto.getMaxPrice()) > 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_price_range_invalid);
        }
    }

    private List<PriceDataSourceFieldDTO> loadBaseFields(Long dataSourceId) {
        if (dataSourceId == null) return List.of();
        return fieldRepo.findByPriceDataSourceIdAndStatus(dataSourceId, ApplicationConstants.ENTITY_ACTIVE)
                .stream()
                .filter(f -> "DECIMAL".equals(f.getType()) && Boolean.TRUE.equals(f.getIsFormula()))
                .map(f -> {
                    PriceDataSourceFieldDTO d = new PriceDataSourceFieldDTO();
                    d.setId(f.getId());
                    d.setFieldKey(f.getFieldKey());
                    d.setFieldName(f.getFieldName());
                    d.setType(f.getType());
                    d.setRole(f.getRole());
                    d.setIsFormula(f.getIsFormula());
                    d.setPriority(f.getPriority());
                    return d;
                })
                .collect(Collectors.toList());
    }
}
