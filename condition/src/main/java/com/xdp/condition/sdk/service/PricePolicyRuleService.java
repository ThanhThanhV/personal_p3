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
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PricePolicyRuleService {

    private static final String DRAFT = "DRAFT";
    private static final String FIX_PRICE = "FIX_PRICE";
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
                    empty.setMethod("SOURCE_PRICE");
                    empty.setRoundingType("NONE");
                    return empty;
                });

        dto.setSourceFields(loadBaseFields(context, policy.getSourceCode()));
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
        result.setSourceFields(loadBaseFields(context, policy.getSourceCode()));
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
        if (!DRAFT.equals(policy.getState())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_invalid_state);
        }
    }

    private void validate(PricePolicyRuleDTO dto) {
        if (StringUtils.isBlank(dto.getMethod())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_method_blank);
        }
        if (FIX_PRICE.equals(dto.getMethod())) {
            if (dto.getFixedPrice() == null) {
                throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_fixed_price_required);
            }
        } else if (!FORMULA.equals(dto.getMethod())) {
            // SOURCE_PRICE, SOURCE_PLUS_PERCENT, SOURCE_PLUS_AMOUNT
            if (StringUtils.isBlank(dto.getBaseField())) {
                throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_base_field_required);
            }
        } else {
            // FORMULA — baseField also required
            if (StringUtils.isBlank(dto.getBaseField())) {
                throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_base_field_required);
            }
        }
        if (dto.getMinPrice() != null && dto.getMaxPrice() != null
                && dto.getMinPrice().compareTo(dto.getMaxPrice()) > 0) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_policy_rule_price_range_invalid);
        }
    }

    private List<PriceDataSourceFieldDTO> loadBaseFields(RequestContext context, String sourceCode) {
        if (StringUtils.isBlank(sourceCode)) return List.of();
        return sourceRepo.findByCompanyIdAndSourceCode(context.getCompanyId(), sourceCode)
                .map(source -> fieldRepo.findByPriceDataSourceId(source.getId())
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
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }
}
