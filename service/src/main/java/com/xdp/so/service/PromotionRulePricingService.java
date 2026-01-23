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
import org.springframework.data.domain.PageImpl;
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
    private PromotionRuleServiceExtend promotionRuleServiceExtend;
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
        PromotionRulePricing promotionRulePricing = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new BusinessException(ConditionConstants.ValidationCode.entity_not_found));
        promotionRulePricing.setType(request.getType());
        promotionRulePricing.setDescription(request.getDescription());
        promotionRulePricing.setDiscountType(request.getDiscountType());
        promotionRulePricing.setDiscountValue(request.getDiscountValue());
        promotionRulePricing.setItemGroup(request.getItemGroup());
        promotionRulePricing.setItemPriceId(request.getItemPriceId());
        promotionRulePricing.setConfigs(request.getConfigs());
        promotionRulePricing.setModifiedDate(new Date());
        promotionRulePricing.setUpdateBy(context.getRequester());
        return repo.save(promotionRulePricing).toDTO();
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
        Page<PromotionRulePricingDTO> page =  repo.getPage(context.getCompanyId(), promotionRuleId, type, discountType, status, pageable);
        List<PromotionRulePricingDTO> list = page.getContent();
        Set<String> itemCodes = list.stream().map(PromotionRulePricingDTO::getItemCode).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> mapItemName = itemClient.getByCode(context, new HashSet<>(itemCodes)).stream().collect(Collectors.toMap(ItemDTO::getCode, ItemDTO::getName));
        list.forEach(p->{
            if(p.getItemCode() != null && mapItemName.get(p.getItemCode()) != null){
                p.setItemName(mapItemName.get(p.getItemCode()));
            }
        });
        return new PageImpl<>(list, pageable, page.getTotalElements());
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
        Map<Long, PromotionRuleDTO> promotionRuleMap = promotionRuleServiceExtend.getPromotionRule(context, request.getData());
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), request.getCurrency());
    }

    public Object getByPromotionIds(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getPromotionRuleIds() == null) throw new BusinessException("promotionRuleIds is required");
        if (request.getCurrency() == null) throw new BusinessException("currency is required");
        Map<Long, PromotionRuleDTO> promotionRuleMap = promotionRuleServiceExtend.service.getByIds(context, request.getPromotionRuleIds()).stream().collect(Collectors.toMap(PromotionRuleDTO::getId, p -> p));
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), request.getCurrency());
    }

    public Object getBySoHeaderId(RequestContext context, PromotionRulePricingRequest request) {
        if (request.getItemCodes() == null) throw new BusinessException("items is required");
        SoHeader soHeader = soHeaderRepo.findByCompanyIdAndId(context.getCompanyId(),request.getSaleOrderId()).orElseThrow(()-> new EntityNotFoundException(SoHeader.class,request.getSaleOrderId()));
        Map<Long, PromotionRuleDTO> promotionRuleMap = promotionRuleServiceExtend.getPromotionRuleBySoHeaderId(context, soHeader);
        return getPromotionRule(context, promotionRuleMap, request.getItemCodes(), soHeader.getCurrency());
    }

    private Object getPromotionRule(RequestContext context, Map<Long, PromotionRuleDTO> promotionRuleMap, List<String> itemCodes, String currency) {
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
//                    copy.setPriceAfterDiscount(calculatePriceAfterDiscount(itemPrice.getPrice(), copy.getDiscountType(), copy.getDiscountValue()));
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
