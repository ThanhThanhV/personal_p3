package com.xdp.so.service;

import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.dto.PromotionScore;
import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.repository.PromotionRuleRepo;
import com.xdp.condition.sdk.service.PromotionRuleService;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.request.PromotionRulePricingRequest;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.model.PromotionRulePricing;
import com.xdp.so.model.SaleOrder;
import com.xdp.so.model.SoHeader;
import com.xdp.so.repository.PromotionRulePricingRepo;
import com.xdp.so.repository.SoHeaderRepo;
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
    private SaleOrderService saleOrderService;
    @Autowired
    private SoHeaderService soHeaderService;
    @Autowired
    private PromotionRuleService promotionRuleService;
    @Autowired
    private ItemClient itemClient;
    @Autowired
    private ItemPriceService itemPriceService;
    @Autowired
    private SoHeaderRepo soHeaderRepo;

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

    public Page<PromotionRulePricingDTO> getPage(RequestContext context, Map<String, Object> request, Pageable pageable) {
        Long promotionRuleId = MapUtils.getLong(request, "promotionRuleId", -1L);
        String discountType = MapUtils.getString(request, "discountType", "#");
        String type = MapUtils.getString(request, "type", "#");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.getPage(context.getCompanyId(), promotionRuleId, type, discountType, status, pageable);
    }

    private void valid(RequestContext context, Long id, PromotionRulePricingDTO request) {
        if (request.getType() == null) throw new BusinessException("type is required");
        if (request.getPromotionRuleId() == null) throw new BusinessException("PromotionRuleId is required");
        PromotionRuleDTO promotionRuleDTO = promotionRuleService.getById(context, request.getPromotionRuleId());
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

    public Object getByInputParam(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getItemCodes() == null) throw new BusinessException("itemCodes is required");
        if (request.getData() == null) throw new BusinessException("data is required");
        List<PromotionScore> promotionScores = promotionRuleService.getPriority(context, request.getData());
        Map<Long, PromotionScore> promotionScoreMap = promotionScores.stream().collect(Collectors.toMap(PromotionScore::getPromotionRuleId, p -> p));
        Map<Long, PromotionRuleDTO> promotionRuleMap = promotionRuleService.getByIds(context, new ArrayList<>(promotionScoreMap.keySet())).stream().peek(p -> p.setScore(promotionScoreMap.get(p.getId()).getScore())).collect(Collectors.toMap(PromotionRuleDTO::getId, p -> p));
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), request.getCurrency());
    }

    public Object getBySaleOrderId(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getItemCodes() == null) throw new BusinessException("items is required");
        SaleOrderDTO saleOrder = saleOrderService.getById(context, request.getSaleOrderId());
        Map<Long, PromotionRuleDTO> promotionRuleMap = saleOrderService.getPromotionRuleBySaleOrderId(context, request.getSaleOrderId());
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), saleOrder.getCurrency());
    }

    public Object getBySoHeaderId(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getItemCodes() == null) throw new BusinessException("items is required");
        SoHeader soHeader = soHeaderRepo.findByCompanyIdAndId(context.getCompanyId(),request.getSaleOrderId()).orElseThrow(()-> new EntityNotFoundException(SoHeader.class,request.getSaleOrderId()));
        Map<Long, PromotionRuleDTO> promotionRuleMap = soHeaderService.getPromotionRuleBySoHeaderId(context, soHeader);
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), soHeader.getCurrency());
    }

    private Object getPromotionRule(RequestContext context, Map<Long, PromotionRuleDTO> promotionRuleMap, List<String> itemCodes, String currency) {
//        Set<String> itemCodes = items.stream().map(ItemDTO::getItemCode).collect(Collectors.toSet());
//        Set<String> groupItems = items.stream().map(ItemDTO::getItemGroup).collect(Collectors.toSet());
        Map<String, String> mapItemGroup = itemClient.getByCode(context, new HashSet<>(itemCodes)).stream().filter(i -> i.getGoodsGroupCode() != null).collect(Collectors.toMap(ItemDTO::getCode, ItemDTO::getGoodsGroupCode));
        List<ItemPriceDTO> itemPrices = itemPriceService.getListByItemCodes(context.getCompanyId(), itemCodes, currency, new Date());
        Map<Long, PromotionRulePricingDTO> mapProAll = new HashMap<>();
        Map<Long, Map<String, PromotionRulePricingDTO>> mapProGroup = new HashMap<>();
        Map<Long, Map<Long, PromotionRulePricingDTO>> mapProItem = new HashMap<>();
        repo.getByPromotionRuleId(context.getCompanyId(), promotionRuleMap.keySet(), mapItemGroup.values(), itemPrices.stream().map(ItemPriceDTO::getId).collect(Collectors.toSet())).forEach(promotionRulePricing -> {
            String type = promotionRulePricing.getType();
            switch (type) {
                case "all": {
                    mapProAll.put(promotionRulePricing.getPromotionRuleId(), promotionRulePricing);
                    break;
                }
                case "group": {
                    mapProGroup.computeIfAbsent(promotionRulePricing.getPromotionRuleId(), k -> new HashMap<>()).put(promotionRulePricing.getItemGroup(), promotionRulePricing);
                    break;
                }
                default: {
                    mapProItem.computeIfAbsent(promotionRulePricing.getPromotionRuleId(), k -> new HashMap<>()).put(promotionRulePricing.getItemPriceId(), promotionRulePricing);
                }
            }
        });
        itemPrices.forEach(itemPrice -> {
            List<PromotionRulePricingDTO> listPricing = new ArrayList<>();
            promotionRuleMap.forEach((promotionRuleId, promotionRuleDTO) -> {
                PromotionRulePricingDTO pricingDTO = mapProItem.getOrDefault(promotionRuleId, new HashMap<>()).get(itemPrice.getId());
                if (pricingDTO == null) {
                    String itemGroup = mapItemGroup.get(itemPrice.getItemCode());
                    if (itemGroup != null) {
                        pricingDTO = mapProGroup.getOrDefault(promotionRuleId, new HashMap<>()).get(itemGroup);
                    }
                }
                if (pricingDTO == null) {
                    pricingDTO = mapProAll.get(promotionRuleId);
                }
                if (pricingDTO != null) {
                    PromotionRulePricingDTO copy = MapperUtils.copy(pricingDTO, new PromotionRulePricingDTO());
                    copy.setPromotionRuleCode(promotionRuleDTO.getCode());
                    copy.setPromotionRuleName(promotionRuleDTO.getName());
                    copy.setPriceAfterDiscount(calculatePriceAfterDiscount(itemPrice.getPrice(), copy.getDiscountType(), copy.getDiscountValue()));
                    copy.setCurrency(itemPrice.getCurrency());
                    listPricing.add(copy);
                }
            });
            itemPrice.setPromotionRules(listPricing);
        });
        return itemPrices;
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
