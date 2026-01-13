package com.xdp.so.service;

import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.repository.PromotionRuleRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.request.ItemDTO;
import com.xdp.scm_so.sdk.request.PromotionRulePricingRequest;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.model.PromotionRulePricing;
import com.xdp.so.model.SaleOrder;
import com.xdp.so.repository.PromotionRulePricingRepo;
import com.xdp.so.utils.ApplicationConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class PromotionRulePricingService {

    @Autowired
    private PromotionRulePricingRepo repo;
    @Autowired
    private PromotionRuleRepo promotionRuleRepo;
    @Autowired
    private SaleOrderService saleOrderService;

    public PromotionRulePricingDTO get(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.entity_not_found)).toDTO();
    }

    public PromotionRulePricingDTO create(RequestContext context, PromotionRulePricingDTO request) {
        valid(context, -1L, request);
        PromotionRulePricing promotionRulePricing = PromotionRulePricing.of(context, request);
        return repo.save(promotionRulePricing).toDTO();
    }

    public PromotionRulePricingDTO update(RequestContext context, Long id, PromotionRulePricingDTO request) {
        valid(context, id, request);
        PromotionRulePricing PromotionRulePricing = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.entity_not_found));
        PromotionRulePricing.setType(request.getType());
        PromotionRulePricing.setDescription(request.getDescription());
        PromotionRulePricing.setDiscountType(request.getDiscountType());
        PromotionRulePricing.setDiscountValue(request.getDiscountValue());
        PromotionRulePricing.setItemGroup(request.getItemGroup());
        PromotionRulePricing.setItemPriceId(request.getItemPriceId());
        PromotionRulePricing.setModifiedDate(new Date());
        PromotionRulePricing.setUpdateBy(context.getRequester());
        return repo.save(PromotionRulePricing).toDTO();
    }

    public List<PromotionRulePricing> getList(RequestContext context, Map<String, Object> request) {
        Long promotionRuleId = MapUtils.getLong(request, "promotionRuleId", -1L);
        String discountType = MapUtils.getString(request, "discountType", "#");
        String type = MapUtils.getString(request, "type", "#");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.getList(context.getCompanyId(), promotionRuleId, type, discountType, status);
    }

    public Page<PromotionRulePricing> getPage(RequestContext context, Map<String, Object> request, Pageable pageable) {
        Long promotionRuleId = MapUtils.getLong(request, "promotionRuleId", -1L);
        String discountType = MapUtils.getString(request, "discountType", "#");
        String type = MapUtils.getString(request, "type", "#");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.getPage(context.getCompanyId(), promotionRuleId, type, discountType, status, pageable);
    }

    private void valid(RequestContext context, Long id, PromotionRulePricingDTO request) {
        if (request.getType() == null) throw new BusinessException("type is required");
        if (request.getPromotionRuleId() == null) throw new BusinessException("PromotionRuleId is required");
        Optional<PromotionRule> optional = promotionRuleRepo.findByCompanyIdAndId(context.getCompanyId(), request.getPromotionRuleId());
        if (optional.isEmpty()) throw new BusinessException("PromotionRulePricingId is invalid");
        PromotionRule PromotionRule = optional.get();
//        if (!PromotionRulePricing.getStatus().equals(ConditionConstants.ENTITY_DRAFT)){
//            throw new BusinessException(ConditionConstants.ValidationCode.status_is_not_draft);
//        }
        switch (request.getType()) {
            case "all": {
                if (repo.existsByCompanyIdAndPromotionRuleIdAndTypeAll(context.getCompanyId(), request.getPromotionRuleId(), id)) {
                    throw new BusinessException(ApplicationConstants.ValidationCode.promotion_rule_pricing_existed);
                }
                break;
            }
            case "group": {
                if (repo.existsByCompanyIdAndPromotionRuleIdAndTypeGroup(context.getCompanyId(), request.getPromotionRuleId(), request.getItemGroup(), id)) {
                    throw new BusinessException(ApplicationConstants.ValidationCode.promotion_rule_pricing_existed);
                }
                break;
            }
            case "item": {
                if (repo.existsByCompanyIdAndPromotionRuleIdAndTypeItem(context.getCompanyId(), request.getPromotionRuleId(), request.getItemPriceId(), id)) {
                    throw new BusinessException(ApplicationConstants.ValidationCode.promotion_rule_pricing_existed);
                }
                break;
            }
            default:
                throw new BusinessException(ApplicationConstants.ValidationCode.promotion_rule_pricing_invalid);
        }
    }

    public Object getBySaleOrderId(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getItems() == null) throw new BusinessException("items is required");
        Set<String> itemCodes = request.getItems().stream().map(ItemDTO::getItemCode).collect(Collectors.toSet());
        Set<String> groupItems = request.getItems().stream().map(ItemDTO::getItemGroup).collect(Collectors.toSet());
        SaleOrderDTO saleOrder = saleOrderService.getById(context, request.getSaleOrderId());
        Map<Long, PromotionRuleDTO> promotionRuleMap = saleOrderService.getPromotionRuleBySaleOrderId(context, request.getSaleOrderId());
        Map<String, Map<String, PromotionRulePricingDTO>> mapItem = new HashMap<>();
        List<PromotionRulePricingDTO> pricingData = repo.getByPromotionRuleId(context.getCompanyId(), promotionRuleMap.keySet(), groupItems, itemCodes, saleOrder.getCurrency());
        // Group by itemCode
        Map<String, List<PromotionRulePricingDTO>> itemPricingMap = pricingData.stream().collect(Collectors.groupingBy(PromotionRulePricingDTO::getItemCode));
        // Build response
        List<ItemPriceDTO> responses = new ArrayList<>();
        for (String itemCode : itemCodes) {
            List<PromotionRulePricingDTO> itemPromotions = itemPricingMap.getOrDefault(itemCode, Collections.emptyList());
            if (itemPromotions.isEmpty()) {
                continue; // Skip nếu không tìm thấy ItemPrice
            }
            // Lấy giá gốc
            PromotionRulePricingDTO firstRecord = itemPromotions.getFirst();
            BigDecimal originalPrice = firstRecord.getPrice();
            itemPromotions = itemPromotions.stream()
                    .filter(p -> p.getPromotionRuleId() != null) // Có promotion
                    .map(p -> {
                        PromotionRuleDTO promotionRule = promotionRuleMap.get(p.getPromotionRuleId());

                        // Tính giá sau khi áp dụng promotion này
                        BigDecimal priceAfterDiscount = calculatePriceAfterDiscount(originalPrice, p.getDiscountType(), p.getDiscountValue()
                        );
                        p.setPromotionRuleCode(promotionRule.getCode());
                        p.setPromotionRuleName(promotionRule.getName());
                        p.setPriceAfterDiscount(priceAfterDiscount);
                        return p;
                    }).toList();

            ItemPriceDTO response = new ItemPriceDTO();
            response.setItemCode(itemCode);
            response.setCurrency(firstRecord.getCurrency());
            response.setPrice(originalPrice);
            response.setPromotionRules(itemPromotions);

            responses.add(response);
        }

        return responses;
    }

    private BigDecimal calculatePriceAfterDiscount(BigDecimal originalPrice, String discountType, BigDecimal discountValue) {
        switch (discountType) {
            case "percent":
                // Giảm theo %
                BigDecimal percentDiscount = originalPrice.multiply(discountValue)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                return originalPrice.subtract(percentDiscount);

            case "amount":
                // Giảm số tiền cố định
                return originalPrice.subtract(discountValue).max(BigDecimal.ZERO);

            case "fix":
                // Giá cố định
                return discountValue;

            default:
                return originalPrice;
        }
    }
}
