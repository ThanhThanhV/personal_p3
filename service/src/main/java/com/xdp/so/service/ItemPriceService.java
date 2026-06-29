package com.xdp.so.service;

import com.xdp.condition.sdk.dto.DiscountRuleDTO;
import com.xdp.condition.sdk.dto.PriceRuleDTO;
import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.model.ItemPriceHistory;
import com.xdp.condition.sdk.repository.ItemPriceHistoryRepo;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import com.xdp.condition.sdk.service.DiscountRuleService;
import com.xdp.condition.sdk.service.PriceRuleService;
import com.xdp.condition.sdk.service.PromotionRuleService;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.api.SharedItemAPI;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.utils.ApplicationConstants;
import org.apache.commons.lang3.ObjectUtils;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ItemPriceService {

    @Autowired
    private ItemPriceRepo repo;

    @Autowired
    private PromotionRuleService promotionRuleService;

    @Autowired
    private PriceRuleService priceRuleService;

    @Autowired
    private DiscountRuleService discountRuleService;

    @Autowired
    private SharedItemAPI sharedItemAPI;

    @Autowired
    private ItemPriceHistoryRepo itemPriceHistoryRepo;

    public ItemPrice findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(ItemPrice.class, id));
    }

    public ItemPrice create(RequestContext context, ItemPrice request) {
        Instant now = context.getRequestTime();

        valid(context, request, null);

        // Gan lai ID item
        // processItem(context, request);

        request.setCompanyId(context.getCompanyId());
        request.setId(SnowflakeId.getInstance().nextId());
        request.setCreateDate(now);
        request.setCreateBy(context.getRequester());
        request.setModifiedDate(now);
        request.setUpdateBy(context.getRequester());
        request.setStatus(ApplicationConstants.ENTITY_ACTIVE);
        return repo.save(request);
    }

    public ItemPrice update(RequestContext context, Long id, ItemPrice request) {
        Instant now = context.getRequestTime();
        ItemPrice itemPrice = findById(context, id);
        //        if (!itemPrice.getStatus().equals(ApplicationConstants.STATUS_NEW))
        //            throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);

        // Gan lai ID item
        // processItem(context, request);

        itemPrice.setCurrency(request.getCurrency());
        itemPrice.setPrice(request.getPrice());
        itemPrice.setType(request.getType());
        itemPrice.setFromDate(request.getFromDate());
        itemPrice.setToDate(request.getToDate());
        itemPrice.setModifiedDate(now);
        itemPrice.setUpdateBy(context.getRequester());
        valid(context, itemPrice, id);
        return repo.save(itemPrice);
    }

    public Page<ItemPrice> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        List<Long> itemIds = List.of(-1L);
        if (request.get("itemId") != null && request.get("itemId") instanceof List<?> list) {
            itemIds = list.stream().map(item -> Long.parseLong(item.toString())).toList();
        } else if (request.get("itemId") != null && request.get("itemId") instanceof Long itemId) {
            itemIds = List.of(itemId);
        }
        String type = MapUtils.getString(request, "type", "#");
        String currency = MapUtils.getString(request, "currency", "#");
        Integer status = MapUtils.getInteger(request, "status", -1);
        String keyword = MapUtils.getString(request, "keyword", "#");
        if (!keyword.equals("#")) keyword = "%" + keyword + "%";
        return repo.search(context.getCompanyId(), itemIds, type, currency, status, keyword, pageable);
    }

    private void processItem(RequestContext context, ItemPrice entity) {
        List<ItemDTO> itemDTOs = sharedItemAPI.getByCodes(context, Set.of(entity.getItemCode()));
        if (ObjectUtils.isNotEmpty(itemDTOs)) {
            ItemDTO itemDTO = itemDTOs.getFirst();
            entity.setItemId(itemDTO.getId());
        }
    }

    /**
     * Upsert từ SAP GET_STOCK_QUOTATION (Ticket #35). Resolve itemId từ itemCode qua SharedItemAPI,
     * filter rule (skip nếu item chưa có trên scm-item hoặc price &lt;= 0), lowercase type khớp valid().
     * <p>Trả về null nếu skip; nếu lỗi → throw để caller log/ack.
     */
    public ItemPrice upsertFromSap(RequestContext context, String itemCode, String currency,
                                   BigDecimal price, String type) {
        if (itemCode == null || itemCode.isBlank()) return null;
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) return null;
        String typeNorm = (type == null ? "fix" : type.toLowerCase());

        // Lookup itemId qua SharedItemAPI (scm-inv REST). Nếu empty → skip.
        // Items không match có thể do scm-inv API filter goods_group/goods_type (SAP MATERIAL_TYPE
        // ZHH/FERT chưa có category goods-type trên MDM). Cần fix upstream:
        //  1) Add categories goods-type mapping SAP types HOẶC
        //  2) scm-inv API relax filter (chấp nhận null goods_type_id).
        List<ItemDTO> items = sharedItemAPI.getByCodes(context, Set.of(itemCode));
        if (ObjectUtils.isEmpty(items)) return null;
        Long itemId = items.getFirst().getId();

        Optional<ItemPrice> existing = repo.findFirstByCompanyIdAndItemCodeAndTypeAndStatus(
                context.getCompanyId(), itemCode, typeNorm, ApplicationConstants.ENTITY_ACTIVE);
        ItemPrice request = ItemPrice.builder()
                .itemCode(itemCode)
                .itemId(itemId)
                .price(price)
                .currency(currency)
                .type(typeNorm)
                .build();
        if (existing.isPresent()) {
            return update(context, existing.get().getId(), request);
        }
        return create(context, request);
    }

    private void valid(RequestContext context, ItemPrice itemPrice, Long id) {
        if (itemPrice.getItemId() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.item_price_id_invalid);
        if (itemPrice.getItemCode() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.item_price_code_invalid);
        if (itemPrice.getCurrency() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.currency_invalid);
        if (itemPrice.getPrice() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.price_invalid);
        else if (itemPrice.getPrice().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException(ApplicationConstants.ValidationCode.price_invalid);
        if (itemPrice.getType() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.type_required);
        if (itemPrice.getType().equals("fix")) {
            if (repo.checkExistItemPriceFix(context.getCompanyId(), itemPrice.getItemId(), id != null ? id : -1))
                throw new BusinessException(ApplicationConstants.ValidationCode.item_price_date_invalid);
        } else if (itemPrice.getType().equals("period")) {
            if (itemPrice.getFromDate() == null)
                throw new BusinessException(ApplicationConstants.ValidationCode.from_date_invalid);
            if (itemPrice.getToDate() != null) {
                if (itemPrice.getToDate().isBefore(itemPrice.getFromDate())) {
                    throw new BusinessException(ApplicationConstants.ValidationCode.from_to_date_invalid);
                }
            }
            if (repo.checkExistItemPricePeriod(context.getCompanyId(), itemPrice.getItemId(), id != null ? id : -1, itemPrice.getFromDate(), itemPrice.getToDate(), itemPrice.getCurrency())) {
                throw new BusinessException(ApplicationConstants.ValidationCode.item_price_date_invalid);
            }
        }
    }

    public List<ItemPrice> getList(RequestContext context, Map<String, Object> request) {
        List<Long> itemIds = List.of(-1L);
        if (request.get("itemId") != null && request.get("itemId") instanceof List<?> list) {
            itemIds = list.stream().map(item -> Long.parseLong(item.toString())).toList();
        } else if (request.get("itemId") != null && request.get("itemId") instanceof Long itemId) {
            itemIds = List.of(itemId);
        }
        String type = MapUtils.getString(request, "type", "#");
        Date date = MapUtils.getDate(request, "date");
        Instant instant = date != null ? date.toInstant() : Instant.now();

        return repo.getList(context.getCompanyId(), itemIds, type, instant);
    }

    public List<ItemPriceDTO> getListByItemCodes(Long cid, Collection<String> itemCodes, String currency, Instant date) {
        return repo.getListByItemCodes(cid, itemCodes, currency, date);
    }

    public List<ItemPriceDTO> getForPromotionRule(RequestContext context, Map<String, Object> request) {
        Map<String, String> mapCodeNameItem = sharedItemAPI.getByBase(context, Map.of("status", -1)).stream().collect(Collectors.toMap(ItemDTO::getCode, i -> i.getName() != null ? i.getName() : i.getCode()));
        Long promotionRuleId = MapUtils.getLong(request, "promotionRuleId");
        if (promotionRuleId == null) throw new BusinessException("promotionRuleId is required");
        String type = MapUtils.getString(request, "type", "#");
        String currency = MapUtils.getString(request, "currency", "#");
        PromotionRuleDTO promotionRule = promotionRuleService.getById(context, promotionRuleId);
        List<ItemPriceDTO> itemPriceDTO = repo.getItemPrices(context.getCompanyId(), type, promotionRule.getFromDate(), promotionRule.getToDate(), currency);
        itemPriceDTO.forEach(item -> {
            if (mapCodeNameItem.get(item.getItemCode()) != null)
                item.setItemName(mapCodeNameItem.get(item.getItemCode()));
        });
        return itemPriceDTO;
    }

    public List<ItemPriceDTO> getForRule(
            RequestContext context,
            Map<String, Object> request
    ) {
        Map<String, ItemDTO> mapItemByCode = sharedItemAPI
                .getByBase(context, Map.of("status", -1))
                .stream()
                .filter(i -> i.getCode() != null)
                .collect(Collectors.toMap(
                        ItemDTO::getCode,
                        Function.identity(),
                        (a, b) -> a
                ));

        RuleDateRange dateRange = resolveRuleDateRange(context, request);

        String type = MapUtils.getString(request, "type", "#");
        String currency = MapUtils.getString(request, "currency", "#");

        List<ItemPriceDTO> itemPrices = repo.getItemPrices(
                context.getCompanyId(),
                type,
                dateRange.fromDate(),
                dateRange.toDate(),
                currency
        );

        itemPrices.forEach(itemPrice -> {
            ItemDTO item = mapItemByCode.get(itemPrice.getItemCode());
            if (ObjectUtils.isEmpty(item)) {
                return;
            }

            if (!Objects.equals(itemPrice.getItemId(), item.getId())) {
                itemPrice.setItemId(item.getId());
            }

            itemPrice.setItemName(item.getName() != null ? item.getName() : item.getCode());
        });

        return itemPrices;
    }

    public Page<ItemPriceHistory> getHistory(
            RequestContext context,
            Long itemPriceId,
            Pageable pageable
    ) {
        return itemPriceHistoryRepo.getHistory(itemPriceId, context.getCompanyId(), pageable);
    }

    private RuleDateRange resolveRuleDateRange(
            RequestContext context,
            Map<String, Object> request
    ) {
        Long priceRuleId = MapUtils.getLong(request, "priceRuleId");
        if (ObjectUtils.isNotEmpty(priceRuleId)) {
            PriceRuleDTO rule = priceRuleService.get(
                    context,
                    priceRuleId
            );

            return new RuleDateRange(
                    rule.getFromDate(),
                    rule.getToDate()
            );
        }

        Long discountRuleId = MapUtils.getLong(request, "discountRuleId");
        if (ObjectUtils.isNotEmpty(discountRuleId)) {
            DiscountRuleDTO rule = discountRuleService.get(
                    context,
                    discountRuleId
            );

            return new RuleDateRange(
                    rule.getFromDate(),
                    rule.getToDate()
            );
        }

        throw new BusinessException("ruleId is required");
    }

    private record RuleDateRange(
            Instant fromDate,
            Instant toDate
    ) {
    }

}
