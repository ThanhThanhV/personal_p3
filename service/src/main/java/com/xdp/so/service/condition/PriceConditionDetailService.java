package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.scm_so.sdk.dto.PCMItemPriceRequest;
import com.xdp.scm_so.sdk.dto.PCMItemPriceRequestDetail;
import com.xdp.so.dto.condition.DiscountDTO;
import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.model.condition.PriceConditionDetail;
import com.xdp.so.model.condition.PriceConditionMapping;
import com.xdp.so.repository.condition.ItemPriceRepo;
import com.xdp.so.repository.condition.PriceConditionDetailRepo;
import com.xdp.so.repository.condition.PriceConditionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class PriceConditionDetailService {
    @Autowired
    private PriceConditionDetailRepo repo;
    @Autowired
    private ItemPriceRepo itemPriceRepo;
    @Autowired
    private PriceConditionRepo priceConditionRepo;

//    public void savePrice(PriceCondition priceCondition) {
//        List<PriceConditionDetail> listSave = new ArrayList<>();
//        Map<String, Object> config = priceCondition.getConfig();
//        if (config != null) {
//            if (config.get("discount") != null && config.get("discount") instanceof Map<?, ?> mapCondition) {
//                String type = MapUtils.getString(mapCondition, "type");
//                if (type == null)
//                    throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
//                Map<Long, DiscountDTO> mapItemPriceDiscount = new HashMap<>();
//                if (mapCondition.get("items") != null && mapCondition.get("items") instanceof List<?> list) {
//                    list.forEach(item -> {
//                        Map<String, Object> itemDiscount = (Map<String, Object>) item;
//                        Long itemPriceId = MapUtils.getLong(itemDiscount, "itemPriceId");
//                        if (itemPriceId != null) {
//                            if (itemDiscount.get("discountType") != null && itemDiscount.get("discountType") instanceof String discountType) {
//                                BigDecimal discountValue = MapUtils.getBigDecimal(itemDiscount, "discountValue");
//                                DiscountDTO discountDTO = DiscountDTO.of(discountType, discountValue);
//                                mapItemPriceDiscount.put(itemPriceId, discountDTO);
//                            } else {
//                                mapItemPriceDiscount.put(itemPriceId, null);
//                            }
//                        }
//                    });
//                }
//                Stream<ItemPriceDTO> itemPriceDTOStream;
//                if (type.equals("include")) {
//                    itemPriceDTOStream = itemPriceRepo.streamByItemPriceId(mapItemPriceDiscount.keySet());
//                } else {
//                    itemPriceDTOStream = itemPriceRepo.streamByCompanyIdAndDateFromTo(priceCondition.getCompanyId(), priceCondition.getFromDate(), priceCondition.getToDate());
//                    if (mapCondition.get("discountType") != null && mapCondition.get("discountType") instanceof String discountType) {
//                        BigDecimal discountValue = MapUtils.getBigDecimal(mapCondition, "discountValue");
//                        DiscountDTO discountDTO = DiscountDTO.of(discountType, discountValue);
//                        mapItemPriceDiscount.put(-1L, discountDTO);
//                    } else {
//                        mapItemPriceDiscount.put(-1L, null);
//                    }
//                }
//                itemPriceDTOStream.forEach(itemPriceDTO -> {
//                    DiscountDTO discountDTO;
//                    if (mapItemPriceDiscount.containsKey(itemPriceDTO.getId())) { // check chứa điều kiện ko được get
//                        discountDTO = mapItemPriceDiscount.get(itemPriceDTO.getId());
//                    } else {
//                        discountDTO = mapItemPriceDiscount.get(-1L);
//                    }
//                    BigDecimal priceAfterDiscount;
//                    String discountType = null;
//                    BigDecimal discountValue = null;
//                    if (discountDTO != null && discountDTO.getType() != null) {
//                        discountType = discountDTO.getType();
//                        BigDecimal price = itemPriceDTO.getPrice();
//                        discountValue = discountDTO.getValue();  // percent hoặc amount hoặc fix
//                        switch (discountType) {
//                            case "percent": {
//                                // value = 10 → 10%
//                                BigDecimal rate = discountValue.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
//                                BigDecimal discount = price.multiply(rate);
//                                BigDecimal after = price.subtract(discount);
//                                priceAfterDiscount = after.max(BigDecimal.ZERO);
//                                break;
//                            }
//                            case "amount": {
//                                // value = amount to subtract
//                                BigDecimal after = price.subtract(discountValue);
//                                priceAfterDiscount = after.max(BigDecimal.ZERO);
//                                break;
//                            }
//                            case "fix": {
//                                // value = final price
//                                priceAfterDiscount = discountValue.max(BigDecimal.ZERO);
//                                break;
//                            }
//                            default:
//                                throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
//                        }
//
//                    } else priceAfterDiscount = itemPriceDTO.getPrice();
//                    listSave.add(PriceConditionDetail.of(priceCondition.getCompanyId(), priceCondition.getCode(),
//                            itemPriceDTO.getId(), itemPriceDTO.getItemCode(), discountType, discountValue, itemPriceDTO.getCurrency(), priceAfterDiscount));
//                });
//            }
//        }
//        repo.deleteByPriceConditionCode(priceCondition.getCompanyId(), priceCondition.getCode());
//        repo.saveAll(listSave);
//    }

    public void saveMappingItemPrice(RequestContext context, PCMItemPriceRequest request) {
        String priceConditionCode = request.getPriceConditionCode();
        PriceCondition priceCondition = priceConditionRepo.findByCompanyIdAndCode(context.getCompanyId(), priceConditionCode).orElseThrow(() -> new BusinessException(ApplicationConstants.ValidationCode.price_condition_code_invalid));
        if (!priceCondition.getStatus().equals(ApplicationConstants.STATUS_NEW))
            throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
        List<PCMItemPriceRequestDetail> items = request.getItems();
        if (items != null && !items.isEmpty()) {
            List<Long> itemPriceIdRemove = new ArrayList<>();
            List<PriceConditionDetail> listSave = new ArrayList<>();
            Map<Long, ItemPriceDTO> mapItemPrice = itemPriceRepo.getListByItemPriceId(items.stream().map(PCMItemPriceRequestDetail::getItemPriceId).filter(Objects::nonNull).collect(Collectors.toSet())).stream().collect(Collectors.toMap(ItemPriceDTO::getId, i -> i));
            items.forEach(itemPriceRequest -> {
                Long itemPriceId = itemPriceRequest.getItemPriceId();
                if (itemPriceId == null)
                    throw new BusinessException(ApplicationConstants.ValidationCode.item_price_id_invalid);
                itemPriceIdRemove.add(itemPriceId);
                if (itemPriceRequest.getAction() != null && itemPriceRequest.getAction().equals("grant")) {
                    ItemPriceDTO itemPriceDTO = mapItemPrice.get(itemPriceId);
                    if (itemPriceDTO == null)
                        throw new BusinessException(ApplicationConstants.ValidationCode.item_price_id_invalid);
                    BigDecimal discountValue = itemPriceRequest.getDiscountValue();
                    String discountType = itemPriceRequest.getDiscountType();
                    if (discountType == null)
                        throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
                    BigDecimal priceAfterDiscount;
                    BigDecimal price = itemPriceDTO.getPrice();
                    switch (discountType) {
                        case "percent": {
                            // value = 10 → 10%
                            BigDecimal rate = discountValue.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
                            BigDecimal discount = price.multiply(rate);
                            BigDecimal after = price.subtract(discount);
                            priceAfterDiscount = after.max(BigDecimal.ZERO);
                            break;
                        }
                        case "amount": {
                            // value = amount to subtract
                            BigDecimal after = price.subtract(discountValue);
                            priceAfterDiscount = after.max(BigDecimal.ZERO);
                            break;
                        }
                        case "fix": {
                            // value = final price
                            priceAfterDiscount = discountValue.max(BigDecimal.ZERO);
                            break;
                        }
                        default:
                            throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
                    }
                    listSave.add(PriceConditionDetail.of(priceCondition.getCompanyId(), priceCondition.getCode(), itemPriceDTO.getId(), itemPriceDTO.getItemCode(), discountType, discountValue, itemPriceDTO.getCurrency(), priceAfterDiscount));
                }
            });
            repo.deleteByPriceConditionCodeAndItemPriceIn(priceCondition.getCompanyId(), priceCondition.getCode(), itemPriceIdRemove);
            repo.saveAll(listSave);
        }
    }
}
